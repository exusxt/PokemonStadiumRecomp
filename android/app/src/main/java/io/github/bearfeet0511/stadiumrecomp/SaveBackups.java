package io.github.bearfeet0511.stadiumrecomp;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.github.bearfeet0511.stadiumrecomp.Lang.tr;

/** One readable, immutable document per save revision. Only fixed local targets are writable. */
final class SaveBackups {
    static final String STADIUM = "pokestadium.us.1.0.bin";
    private static final Pattern VERSION = Pattern.compile(
            "(\\d{8}-\\d{6}-\\d{3})_([0-9a-f]{64})_(.+)");
    private final Context context;
    private final ContentResolver resolver;
    private final Uri tree, folder;
    final List<Entry> entries = new ArrayList<>();

    static final class Entry {
        final Uri uri;
        final String name, hash, date;
        final long time;
        Entry(Uri uri, String filename, long modified) {
            this.uri = uri;
            Matcher match = VERSION.matcher(filename);
            boolean version = match.matches();
            name = version ? match.group(3) : filename;
            hash = version ? match.group(2) : null;
            time = modified;
            date = modified > 0 ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(new Date(modified)) : version ? match.group(1) : "—";
        }
        boolean stadium() { return STADIUM.equals(name); }
        String label() { return date + "   " + name; }
    }

    SaveBackups(Context context, String location) throws IOException {
        this.context = context;
        resolver = context.getContentResolver();
        tree = Uri.parse(location);
        Uri root = document(DocumentsContract.getTreeDocumentId(tree));
        Uri found = null;
        try (Cursor c = children(root)) {
            while (c.moveToNext()) {
                if ("StadiumRecomp".equals(c.getString(1)) && Document.MIME_TYPE_DIR.equals(c.getString(2))) {
                    found = document(c.getString(0));
                    break;
                }
            }
        }
        folder = found != null ? found : create(root, Document.MIME_TYPE_DIR, "StadiumRecomp");
        try (Cursor c = children(folder)) {
            while (c.moveToNext()) {
                String filename = c.getString(1);
                if (filename == null || Document.MIME_TYPE_DIR.equals(c.getString(2))) continue;
                Entry entry = new Entry(document(c.getString(0)), filename, c.getLong(3));
                if (entry.stadium() || entry.name.toLowerCase(Locale.ROOT).endsWith(".sav"))
                    entries.add(entry);
            }
        }
        entries.sort((a, b) -> Long.compare(b.time, a.time));
    }

    private Uri document(String id) { return DocumentsContract.buildDocumentUriUsingTree(tree, id); }

    private Cursor children(Uri parent) throws IOException {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent));
        Cursor c = resolver.query(children, new String[]{Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED}, null, null, null);
        if (c == null) throw new IOException("StadiumRecomp");
        return c;
    }

    private Uri create(Uri parent, String type, String name) throws IOException {
        Uri result = DocumentsContract.createDocument(resolver, parent, type, name);
        if (result == null) throw new IOException(name);
        return result;
    }

    static File local(File dir, Map<String,String> config, int player) {
        if (player == 0) return new File(dir, "saves/" + STADIUM);
        String key = "p" + player;
        String path = config.get(key + "_save");
        if (path == null || path.isEmpty()) {
            String rom = config.get(key + "_rom");
            if (rom == null || rom.isEmpty()) return null;
            path = rom.replaceFirst("\\.[^./]+$", "") + ".sav";
        }
        return new File(dir, path);
    }

    static byte[] checked(InputStream input, boolean stadium, String hash) throws IOException {
        if (input == null) throw new IOException(tr("Cannot read backup", "Copia ilegible", "Sicherung nicht lesbar", "Impossible de lire la copie", "Impossibile leggere il backup"));
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = input.read(buffer)) != -1) {
            data.write(buffer, 0, n);
            if (data.size() > 1024 * 1024) break;
        }
        byte[] bytes = data.toByteArray();
        if ((stadium ? bytes.length != 131072 : bytes.length < 32768 || bytes.length > 1024 * 1024)
                || (hash != null && !hash.equals(SaveSync.sha256(bytes)))) {
            throw new IOException(tr("Invalid save size or checksum", "Tamaño o suma de verificación incorrectos",
                    "Dateigröße oder Prüfsumme stimmt nicht", "Taille ou somme de contrôle incorrecte", "Dimensioni o somma di controllo non valide"));
        }
        return bytes;
    }

    byte[] read(Entry entry) throws IOException {
        try (InputStream input = resolver.openInputStream(entry.uri)) {
            return checked(input, entry.stadium(), entry.hash);
        }
    }

    // Stage on the same filesystem so a failed write cannot truncate the active save.
    static File install(File dir, int player, byte[] data) throws IOException {
        File current = new File(dir, "saves/" + STADIUM);
        File parent = new File(dir, player == 0 ? "saves" : "carts");
        java.nio.file.Files.createDirectories(parent.toPath());
        File temp = File.createTempFile("restore-P" + player + "-", ".sav", parent);
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                out.write(data);
                out.getFD().sync();
            }
            if (player == 0 && !temp.renameTo(current)) throw new IOException(current.getName());
        } catch (IOException e) {
            temp.delete();
            throw e;
        }
        return player == 0 ? current : temp;
    }

    String save(File file, int player) throws IOException {
        String name = file.getName();
        if (player != 0) {
            if (!name.toLowerCase(Locale.ROOT).endsWith(".sav")) name += ".sav";
            name = "P" + player + "-" + name;
        }
        byte[] bytes;
        try (InputStream input = new FileInputStream(file)) {
            bytes = checked(input, player == 0, null);
        }
        String hash = SaveSync.sha256(bytes);
        for (Entry entry : entries) {
            if (entry.name.equals(name) && hash.equals(entry.hash)) {
                try {
                    read(entry);
                    return entry.label();
                } catch (IOException damaged) {
                    break; // Write a fresh revision without touching the old one.
                }
            }
        }
        Date now = new Date();
        String filename = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(now) + "_" + hash + "_" + name;
        Uri uri = create(folder, "application/octet-stream", filename);
        SaveSync.write(context, uri, bytes);
        // Reject renamed or truncated documents that would lose their checksum or type.
        try (Cursor metadata = resolver.query(uri, new String[]{Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (metadata == null || !metadata.moveToFirst() || !filename.equals(metadata.getString(0)))
                throw new IOException(filename);
        }
        Entry saved = new Entry(uri, filename, now.getTime());
        read(saved);
        return saved.label();
    }
}
