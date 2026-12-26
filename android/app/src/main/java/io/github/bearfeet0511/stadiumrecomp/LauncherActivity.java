package io.github.bearfeet0511.stadiumrecomp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The first screen: pick the Stadium ROM and each player's Transfer Pak cart and
 * save, change settings, then Play. Everything is written to launcher.cfg and
 * rom.cfg in the app folder, which the game reads at startup (the same keys as
 * the PC launcher). Files picked with Android's file picker are copied into the
 * app folder, because the game needs real file paths.
 */
public class LauncherActivity extends Activity {
    private static final String TAG = "StadiumRecomp";
    private static final String ITALIAN_MD5 = "a81321759af38beb30a40fdaca2ea22a";
    private static final String FRENCH_MD5 = "0e85a098d0f0e8a7eb572a69612a6873";
    private static final String SPANISH_MD5 = "d14a499bc4e324974eae3e42dec58625";
    private static final String GERMAN_MD5 = "24be2ccb0dea0755908c02bf67e22fe5";
    private static final String ROM_MD5 = "ed1378bc12115f71209a77844965ba50"; // Pokemon Stadium (US v1.0)

    private static final int PICK_ROM = 1;
    private static final int PICK_CART = 10;   // + player index
    private static final int PICK_SAVE = 20;   // + player index
    private static final int EXPORT_SAVE = 30; // + player index
    private static final int PICK_BACKUP_DIR = 40;
    private static final int PICK_HTC = 51;
    private Switch hdTextures;
    private static final int PICK_LANG_ROM = 50;

    // GitHub releases of this fork; Android builds are attached as
    // StadiumRecomp-android-<versionName>-<versionCode>.apk.
    private static final String RELEASES_URL = "https://api.github.com/repos/exusxt/PokemonStadiumRecomp/releases?per_page=20";
    private static final java.util.regex.Pattern APK_NAME = java.util.regex.Pattern.compile("^StadiumRecomp-android-.*-(\\d+)\\.apk$");
    private static final String ACTION_INSTALL_STATUS = "io.github.bearfeet0511.stadiumrecomp.INSTALL_STATUS";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private File dir;
    private final Map<String, String> cfg = new LinkedHashMap<>();

    private TextView romStatus, message;
    private final TextView[] cartStatus = new TextView[2];
    private final TextView[] saveStatus = new TextView[2];
    private Button playButton, updateButton;
    private TextView backupStatus, langStatus;
    private BattlePanel panel;
    private boolean busy;
    private String updateUrl, updateName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dir = getExternalFilesDir(null);
        readConfig();
        // Keep users of the experimental 6× profiles on the remaining enhanced preset.
        String profile = cfg.get("graphics_profile");
        if ("ultra".equals(profile) || "extreme".equals(profile)) {
            cfg.put("graphics_profile", "enhanced");
        }
        Lang.set(cfg.get("language"));
        setContentView(buildUi());
        refresh();
        automaticBackup();
        if (!"off".equals(cfg.get("check_updates"))) new Thread(this::checkForUpdate).start();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (ACTION_INSTALL_STATUS.equals(intent.getAction())) onInstallStatus(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        showPanel();
    }

    @Override
    protected void onPause() {
        if (panel != null) {
            panel.dismiss();
            panel = null;
        }
        super.onPause();
    }

    // ---- UI -----------------------------------------------------------------

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(16, 22, 38));
        scroll.setFillViewport(true);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(24), dp(16), dp(24), dp(24));
        FrameLayoutCompat.center(scroll, column, dp(720));

        TextView title = text("Stadium Recomp", 26, Color.WHITE, true);
        column.addView(title);
        column.addView(text(tr("Version ", "Versión ", "Version ", "Version ", "Versione ") + versionName(), 13, Color.rgb(150, 160, 185), false));
        updateButton = button("", v -> startUpdate());
        updateButton.setVisibility(View.GONE);
        updateButton.setBackground(stateBackground(Color.rgb(40, 140, 70), Color.rgb(60, 180, 90)));
        column.addView(updateButton);

        column.addView(header(tr("Game", "Juego", "Spiel", "Jeu", "Gioco")));
        romStatus = text("", 15, Color.rgb(200, 206, 222), false);
        column.addView(romStatus);
        column.addView(button(tr("Choose Pokémon Stadium ROM (US v1.0)", "Elegir ROM de Pokémon Stadium (EE. UU. v1.0)", "Pokémon Stadium (US 1.0) auswählen", "Choisir la ROM Pokémon Stadium (US v1.0)", "Scegli ROM di Pokémon Stadium (USA v1.0)"), v -> pick(PICK_ROM)));

        for (int p = 0; p < 2; p++) {
            final int player = p;
            column.addView(header(tr("Transfer Pak – Player ", "Transfer Pak – Jugador ", "Transfer Pak – Spieler ", "Transfer Pak – Joueur ", "Transfer Pak – Giocatore ") + (p + 1)));
            cartStatus[p] = text("", 15, Color.rgb(200, 206, 222), false);
            column.addView(cartStatus[p]);
            LinearLayout cartRow = row();
            cartRow.addView(button(tr("Choose Game Boy ROM", "Elegir ROM de Game Boy", "Game-Boy-ROM auswählen", "Choisir une ROM Game Boy", "Scegli ROM Game Boy"), v -> pick(PICK_CART + player)), weight());
            cartRow.addView(button(tr("Remove cart", "Quitar cartucho", "Modul entfernen", "Retirer la cartouche", "Rimuovi cartuccia"), v -> removeCart(player)), weight());
            column.addView(cartRow);
            saveStatus[p] = text("", 15, Color.rgb(200, 206, 222), false);
            column.addView(saveStatus[p]);
            column.addView(button(tr("Choose save (.sav)", "Elegir partida (.sav)", "Spielstand auswählen (.sav)", "Choisir une sauvegarde (.sav)", "Scegli salvataggio (.sav)"), v -> pick(PICK_SAVE + player)));
        }

        column.addView(header(tr("Language", "Idioma", "Sprache", "Langue", "Lingua")));
        column.addView(button(tr("Language: ", "Idioma: ", "Sprache: ", "Langue : ", "Lingua: ") + languageName(cfg.get("language")), v -> chooseLanguage()));
        langStatus = text("", 15, Color.rgb(200, 206, 222), false);
        column.addView(langStatus);
        column.addView(button(tr("Choose the German, Spanish, French or Italian Pokémon Stadium ROM", "Elegir la ROM alemana, española, francesa o italiana de Pokémon Stadium", "Sprach-ROM auswählen (DE, ES, FR, IT)", "Choisir la ROM allemande, espagnole, française ou italienne de Pokémon Stadium", "Scegli ROM in italiano, tedesco, spagnolo o francese"),
                v -> pick(PICK_LANG_ROM)));

        column.addView(header(tr("Settings", "Ajustes", "Einstellungen", "Paramètres", "Impostazioni")));
        column.addView(graphicsProfileButton());
        column.addView(button(tr("Import HD textures (.htc)", "Importar texturas HD (.htc)", "HD-Texturen importieren (.htc)", "Importer des textures HD (.htc)", "Importa texture HD (.htc)"),
                v -> pick(PICK_HTC)));
        hdTextures = toggle(tr("HD textures", "Texturas HD", "HD-Texturen", "Textures HD", "Texture HD"),
                tr("Optional, independent of the graphics profile", "Opcional, independiente del perfil gráfico",
                        "Optional, unabhängig vom Grafikprofil", "Facultatif, indépendant du profil graphique", "Facoltative, indipendenti dal profilo grafico"),
                new File(dir, HtcImport.FILE).isFile() && "on".equals(cfg.get("hd_textures")),
                (b, on) -> cfg.put("hd_textures", on ? "on" : "off"));
        column.addView(hdTextures);
        column.addView(toggle(tr("Widescreen battles (experimental)", "Combates en panorámico (experimental)", "Breitbildkämpfe (experimentell)", "Combats en écran large (expérimental)", "Lotte in formato panoramico (sperimentale)"),
                tr("Menus stay 4:3; a few battle effects may not fill the screen yet", "Los menús siguen en 4:3; algunos efectos aún no ocupan toda la pantalla", "Menüs bleiben im Format 4:3. Manche Kampfeffekte füllen das Bild noch nicht aus.", "Les menus restent en 4:3. Certains effets de combat ne couvrent pas tout l’écran.", "I menu restano in 4:3. Alcuni effetti di lotta potrebbero non coprire lo schermo."),
                "widescreen".equals(cfg.get("aspect_ratio")),
                (b, on) -> cfg.put("aspect_ratio", on ? "widescreen" : "original")));
        column.addView(toggle(tr("60 fps (experimental)", "60 fps (experimental)", "60 FPS (experimentell)", "60 images/s (expérimental)", "60 fps (sperimentale)"),
                tr("Adds in-between frames; brief glitches on fast motion", "Añade fotogramas intermedios; fallos breves en movimientos rápidos", "Erzeugt Zwischenbilder. Bei schnellen Bewegungen können kurz Bildfehler auftreten.", "Ajoute des images intermédiaires. De brefs défauts peuvent apparaître lors des mouvements rapides.", "Aggiunge fotogrammi intermedi. I movimenti rapidi possono causare brevi anomalie."),
                "60".equals(cfg.get("framerate")),
                (b, on) -> cfg.put("framerate", on ? "60" : "30")));
        column.addView(toggle(tr("Battle panel (dual-screen devices)", "Panel de combate (dispositivos de doble pantalla)", "Kampfansicht auf dem zweiten Bildschirm", "Panneau de combat (appareils à deux écrans)", "Pannello di lotta (dispositivi a due schermi)"),
                tr("Moves, team and tap controls on the second screen, e.g. the AYN Thor's bottom screen",
                        "Movimientos, equipo y controles táctiles en la segunda pantalla, como la inferior de la AYN Thor", "Attacken, Team und Touch-Steuerung auf dem zweiten Bildschirm, etwa dem unteren Display des AYN Thor", "Capacités, équipe et commandes tactiles sur le second écran, par exemple l’écran inférieur de l’AYN Thor", "Mosse, squadra e comandi tattili sul secondo schermo, ad esempio quello inferiore di AYN Thor"),
                !"off".equals(cfg.get("bottom_screen")),
                (b, on) -> cfg.put("bottom_screen", on ? "on" : "off")));

        column.addView(toggle(tr("Check for updates", "Buscar actualizaciones", "Nach Updates suchen", "Rechercher les mises à jour", "Cerca aggiornamenti"),
                tr("Looks for a newer build on GitHub when the launcher opens", "Busca una versión nueva en GitHub al abrir el lanzador", "Beim Start auf GitHub nach einer neueren Version suchen", "Recherche une nouvelle version sur GitHub à l’ouverture du lanceur", "Cerca una nuova versione su GitHub all’apertura dell’app"),
                !"off".equals(cfg.get("check_updates")),
                (b, on) -> cfg.put("check_updates", on ? "on" : "off")));

        column.addView(header(tr("Save backups", "Copias de seguridad", "Spielstände sichern", "Copies de sauvegarde", "Copie di sicurezza")));
        backupStatus = text("", 15, Color.rgb(200, 206, 222), false);
        column.addView(backupStatus);
        column.addView(button(tr("Choose backup folder", "Elegir carpeta de copias", "Sicherungsordner auswählen", "Choisir le dossier de sauvegarde", "Scegli cartella di backup"), v -> chooseBackupFolder()));
        LinearLayout actions = row();
        saveNow = button(backupTitle(), v -> backupNow());
        restore = button(restoreTitle(), v -> chooseRestore());
        actions.addView(saveNow, weight());
        actions.addView(restore, weight());
        column.addView(actions);
        backupResult = text("", 14, Color.WHITE, false);
        column.addView(backupResult);

        message = text("", 14, Color.rgb(250, 204, 40), false);
        message.setPadding(0, dp(12), 0, 0);
        column.addView(message);

        playButton = button(tr("Play", "Jugar", "Spielen", "Jouer", "Gioca"), v -> play());
        playButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64));
        lp.topMargin = dp(16);
        column.addView(playButton, lp);
        return scroll;
    }

    private static String tr(String english, String spanish, String german, String french, String italian) {
        return Lang.tr(english, spanish, german, french, italian);
    }

    private static String languageName(String code) {
        if ("es".equals(code)) return "Español";
        if ("de".equals(code)) return "Deutsch";
        if ("fr".equals(code)) return "Français";
        if ("it".equals(code)) return "Italiano";
        return "English";
    }

    private Button graphicsProfileButton() {
        String title = tr("Graphics profile", "Perfil gráfico", "Grafikprofil", "Profil graphique", "Profilo grafico");
        String[] keys = {"vanilla", "vanilla_enhanced", "original", "enhanced"};
        String noMsaa = tr("no MSAA", "sin MSAA", "ohne MSAA", "sans MSAA", "senza MSAA");
        String[] labels = {"Vanilla (1×, " + noMsaa + ")",
                "Vanilla Enhanced (1×, 2× MSAA)",
                tr("Standard", "Estándar", "Standard", "Standard", "Standard") + " (3×, " + noMsaa + ")",
                "Enhanced (4×, 2× MSAA)"};
        java.util.List<String> profiles = java.util.Arrays.asList(keys);
        int standard = profiles.indexOf("original");
        int selected = profiles.indexOf(cfg.get("graphics_profile"));
        return button(title + ": " + labels[selected < 0 ? standard : selected], v -> {
            int checked = profiles.indexOf(cfg.get("graphics_profile"));
            new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                    .setTitle(title)
                    .setSingleChoiceItems(labels, checked < 0 ? standard : checked, (dialog, index) -> {
                        cfg.put("graphics_profile", keys[index]);
                        writeConfig();
                        ((Button) v).setText(title + ": " + labels[index]);
                        dialog.dismiss();
                    })
                    .show();
        });
    }

    private void chooseLanguage() {
        if (busy) return;
        String[] codes = {"en", "es", "fr", "de", "it"};
        String[] labels = new String[codes.length];
        for (int i = 0; i < codes.length; ++i) labels[i] = languageName(codes[i]);
        int selected = java.util.Arrays.asList(codes).indexOf(cfg.get("language"));
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                .setTitle(tr("Language", "Idioma", "Sprache", "Langue", "Lingua"))
                .setSingleChoiceItems(labels, Math.max(0, selected), (dialog, index) -> {
                    dialog.dismiss();
                    setLanguage(codes[index]);
                }).show();
    }

    private void setLanguage(String next) {
        cfg.put("language", next);
        String rom = cfg.get("language_rom_" + next);
        if (rom != null && new File(dir, rom).isFile()) cfg.put("language_rom", rom);
        else cfg.remove("language_rom");
        Lang.set(next);
        writeConfig();
        setContentView(buildUi());
        refresh();
        // The game text needs that version's ROM: ask for it straight away.
        if (!"en".equals(next) && cfg.get("language_rom") == null) {
            pick(PICK_LANG_ROM);
        }
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private TextView header(String s) {
        TextView t = text(s, 18, Color.rgb(120, 220, 255), true);
        t.setPadding(0, dp(20), 0, dp(4));
        return t;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        lp.setMargins(0, dp(4), dp(8), dp(4));
        return lp;
    }

    /** Buttons show a clear outline when a controller has focus on them. */
    private Button button(String label, View.OnClickListener onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setFocusable(true);
        b.setBackground(stateBackground(Color.rgb(44, 70, 120), Color.rgb(64, 100, 170)));
        b.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        lp.setMargins(0, dp(4), 0, dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private Switch toggle(String label, String detail, boolean on, CompoundButton.OnCheckedChangeListener change) {
        Switch s = new Switch(this);
        s.setText(label + "\n" + detail);
        s.setTextColor(Color.WHITE);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setChecked(on);
        s.setFocusable(true);
        s.setPadding(dp(12), dp(8), dp(12), dp(8));
        s.setBackground(stateBackground(Color.rgb(30, 38, 58), Color.rgb(50, 64, 96)));
        s.setOnCheckedChangeListener((b, value) -> {
            change.onCheckedChanged(b, value);
            writeConfig();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(4));
        s.setLayoutParams(lp);
        return s;
    }

    private StateListDrawable stateBackground(int normal, int focused) {
        StateListDrawable states = new StateListDrawable();
        GradientDrawable f = new GradientDrawable();
        f.setColor(focused);
        f.setCornerRadius(dp(10));
        f.setStroke(dp(3), Color.rgb(255, 204, 64));
        GradientDrawable n = new GradientDrawable();
        n.setColor(normal);
        n.setCornerRadius(dp(10));
        states.addState(new int[] { android.R.attr.state_focused }, f);
        states.addState(new int[] { android.R.attr.state_pressed }, f);
        states.addState(new int[] {}, n);
        return states;
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    // Controller: A selects, B goes back, Start plays.
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_BUTTON_A) {
            return super.dispatchKeyEvent(new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(),
                    KeyEvent.KEYCODE_DPAD_CENTER, event.getRepeatCount(), event.getMetaState()));
        }
        if (code == KeyEvent.KEYCODE_BUTTON_START && event.getAction() == KeyEvent.ACTION_UP) {
            play();
            return true;
        }
        if (code == KeyEvent.KEYCODE_BUTTON_B && event.getAction() == KeyEvent.ACTION_UP) {
            if (!busy) finish();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    // ---- State --------------------------------------------------------------

    private File romFile() {
        File rom = new File(dir, "baserom.z64");
        return rom.exists() ? rom : null;
    }

    private void refresh() {
        hdTextures.setEnabled(!busy && new File(dir, HtcImport.FILE).isFile());
        File rom = romFile();
        romStatus.setText(rom != null ? tr("ROM: ready", "ROM: lista", "ROM bereit", "ROM prête", "ROM pronta") : tr("ROM: not chosen yet", "ROM: sin elegir", "Noch keine ROM ausgewählt", "Aucune ROM sélectionnée", "Nessuna ROM selezionata"));
        for (int p = 0; p < 2; p++) {
            String c = cfg.get("p" + (p + 1) + "_rom");
            String s = cfg.get("p" + (p + 1) + "_save");
            cartStatus[p].setText(tr("Cart: ", "Cartucho: ", "Modul: ", "Cartouche : ", "Cartuccia: ") + (c != null && !c.isEmpty() && new File(dir, c).exists() ? new File(c).getName() : tr("none", "ninguno", "keins", "aucune", "nessuna")));
            String linked = cfg.get("p" + (p + 1) + "_save_uri");
            boolean hasSave = s != null && !s.isEmpty() && new File(dir, s).exists();
            saveStatus[p].setText(tr("Save: ", "Partida: ", "Spielstand: ", "Sauvegarde : ", "Salvataggio: ") + (!hasSave ? tr("none", "ninguna", "keiner", "aucune", "nessuna")
                    : new File(s).getName() + (linked != null && !linked.isEmpty()
                            ? tr("  (linked: Stadium's changes are saved straight to your file)",
                                 "  (vinculada: los cambios de Stadium se guardan directamente en tu archivo)", "  (verknüpft – Stadium speichert direkt in deiner Datei)", "  (liée, les modifications sont enregistrées directement dans votre fichier)", "  (collegato, Stadium salva le modifiche direttamente nel file)")
                            : tr("  (not linked: choose it again to save changes to your own file)",
                                 "  (sin vincular: elígela otra vez para guardar los cambios en tu propio archivo)", "  (nicht verknüpft – erneut auswählen, um in deiner Datei zu speichern)", "  (non liée, sélectionnez-la à nouveau pour enregistrer les modifications dans votre fichier)", "  (non collegato, selezionalo di nuovo per salvare le modifiche nel tuo file)"))));
        }
        playButton.setEnabled(rom != null && !busy);
        playButton.setAlpha(playButton.isEnabled() ? 1f : 0.5f);
        String tree = cfg.get("backup_tree");
        saveNow.setEnabled(!busy && tree != null && !tree.isEmpty());
        restore.setEnabled(saveNow.isEnabled());
        saveNow.setAlpha(saveNow.isEnabled() ? 1f : 0.5f);
        restore.setAlpha(saveNow.getAlpha());
        backupStatus.setText(tree == null || tree.isEmpty()
                ? tr("Not set. Saves live in the app folder, which Android deletes if the app is uninstalled.",
                     "Sin elegir. Las partidas están en la carpeta de la app, que Android borra si desinstalas la app.", "Kein Ordner ausgewählt. Android löscht die Spielstände im App-Ordner bei der Deinstallation.", "Aucun dossier choisi. Android supprimera les sauvegardes de l’application si vous la désinstallez.", "Nessuna cartella selezionata. Se disinstalli l’app, Android elimina i salvataggi nella cartella dell’app.")
                : tr("Auto-backup on launch and Play — ", "Copia al abrir y jugar — ", "Automatisch beim Öffnen und vor dem Spielen — ", "Copie automatique à l’ouverture et avant de jouer — ", "Backup automatico all’apertura e prima di giocare — ") + Uri.decode(Uri.parse(tree).getLastPathSegment()) + "/StadiumRecomp");
        String langRom = cfg.get("language_rom");
        boolean other = !"English".equals(languageName(cfg.get("language")));
        boolean haveLangRom = langRom != null && !langRom.isEmpty() && new File(dir, langRom).exists();
        langStatus.setText(!other ? tr("Game text: English (from your US ROM)", "Texto del juego: inglés (de tu ROM de EE. UU.)", "Spieltext auf Englisch (US-ROM)", "Texte en anglais (ROM américaine)", "Testo in inglese (ROM USA)")
                : haveLangRom ? tr("Language ROM: ", "ROM de idioma: ", "Sprach-ROM: ", "ROM de langue : ", "ROM di lingua: ") + langRom
                : tr("Choose your German, Spanish, French or Italian Pokémon Stadium ROM below. Until then the game is in English.",
                     "Elige abajo tu ROM alemana, española, francesa o italiana de Pokémon Stadium; hasta entonces el juego estará en inglés.", "Wähle unten die deutsche, spanische, französische oder italienische ROM. Bis dahin bleibt der Spieltext englisch.", "Choisissez la ROM allemande, espagnole, française ou italienne ci-dessous. En attendant, le jeu reste en anglais.", "Scegli una ROM italiana, tedesca, spagnola o francese. Fino ad allora il gioco sarà in inglese."));
    }

    private void say(String s) {
        ui.post(() -> message.setText(s));
    }

    private void readConfig() {
        cfg.clear();
        File f = new File(dir, "launcher.cfg");
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (line.startsWith("#") || eq <= 0) continue;
                cfg.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        } catch (IOException e) {
            Log.w(TAG, "launcher.cfg not readable", e);
        }
    }

    private Map<String, String> savedConfig;

    private boolean writeConfig() {
        File target = new File(dir, "launcher.cfg");
        if (cfg.equals(savedConfig) && target.isFile()) return true;
        File temp = new File(dir, "launcher.cfg.tmp");
        try {
            StringBuilder text = new StringBuilder("# Written by the Stadium Recomp launcher. Paths are relative to this folder.\n");
            for (Map.Entry<String, String> e : cfg.entrySet()) {
                text.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            }
            java.nio.file.Files.write(temp.toPath(), text.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if (!temp.renameTo(target)) throw new IOException("launcher.cfg");
            savedConfig = new LinkedHashMap<>(cfg);
            return true;
        } catch (IOException e) {
            temp.delete();
            say(tr("Couldn't save settings: ", "No se pudieron guardar los ajustes: ", "Einstellungen konnten nicht gespeichert werden: ", "Impossible d’enregistrer les paramètres : ", "Impossibile salvare le impostazioni: ") + e.getMessage());
            return false;
        }
    }

    private void play() {
        if (busy || romFile() == null || !writeConfig()) return;
        busy = true;
        refresh();
        progress(tr("Syncing your saves…", "Sincronizando tus partidas…", "Spielstände werden synchronisiert…", "Synchronisation des sauvegardes…", "Sincronizzazione dei salvataggi…"), -1);
        Map<String,String> snapshot = new LinkedHashMap<>(cfg);
        new Thread(() -> {
            // Pull in changes made to the players' own save files since last time
            // (e.g. in an emulator), so Stadium sees the latest Pokémon.
            java.util.List<String> warnings = SaveSync.syncBeforePlay(this, dir, snapshot);
            backupSaves(snapshot);
            progressDone();
            ui.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!warnings.isEmpty()) {
                    new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                            .setMessage(android.text.TextUtils.join("\n\n", warnings))
                            .setPositiveButton(tr("Play", "Jugar", "Spielen", "Jouer", "Gioca"), (d, w) -> startGame())
                            .setCancelable(false)
                            .show();
                } else {
                    startGame();
                }
            });
        }).start();
    }

    private void startGame() {
        // Keep busy set until finish so a second Play event cannot relaunch SDL.
        if (isFinishing() || isDestroyed()) return;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    // ---- Files --------------------------------------------------------------

    private void pick(int request) {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        // Saves stay linked so Stadium's changes can be written back to them.
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, request);
    }

    private void removeCart(int player) {
        String key = "p" + (player + 1);
        cfg.remove(key + "_rom");
        cfg.remove(key + "_save");
        cfg.remove(key + "_save_uri");
        writeConfig();
        refresh();
        say(tr("Player " + (player + 1) + "'s Transfer Pak is empty (the files stay in the carts folder).",
                "El Transfer Pak del jugador " + (player + 1) + " está vacío (los archivos siguen en la carpeta carts).", "Das Transfer Pak von Spieler " + (player + 1) + " ist leer. Die Dateien bleiben im Ordner carts.", "Le Transfer Pak du joueur " + (player + 1) + " est vide. Les fichiers restent dans le dossier carts.", "Il Transfer Pak del giocatore " + (player + 1) + " è vuoto. I file restano nella cartella carts."));
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (request == PICK_BACKUP_DIR) {
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (SecurityException e) {
                backupResult.setText(tr("Choose a writable folder.", "Elige una carpeta con permiso de escritura.",
                        "Bitte einen beschreibbaren Ordner wählen.", "Choisissez un dossier accessible en écriture.", "Scegli una cartella con accesso in scrittura."));
                return;
            }
            String previous = cfg.put("backup_tree", uri.toString());
            if (!writeConfig()) {
                if (previous == null) cfg.remove("backup_tree");
                else cfg.put("backup_tree", previous);
                return;
            }
            refresh();
            backupResult.setText(tr("Folder selected. Back up or restore now.", "Carpeta elegida. Puedes guardar o restaurar.",
                    "Ordner ausgewählt. Jetzt sichern oder wiederherstellen.", "Dossier sélectionné. Vous pouvez créer ou restaurer une copie.", "Cartella selezionata. Ora puoi creare o ripristinare un backup."));
            return;
        }
        busy = true;
        refresh();
        progress(tr("Copying the file…", "Copiando el archivo…", "Datei wird kopiert…", "Copie du fichier…", "Copia del file…"), -1);
        new Thread(() -> {
            try {
                if (request == PICK_ROM) importRom(uri);
                else if (request == PICK_HTC) {
                    try (InputStream input = getContentResolver().openInputStream(uri)) {
                        if (input == null) throw new IOException("HTC");
                        int count = HtcImport.install(input, dir);
                        ui.post(() -> hdTextures.setChecked(true));
                        say(count + tr(" HD textures imported", " texturas HD importadas", " HD-Texturen importiert", " textures HD importées", " texture HD importate"));
                    }
                }
                else if (request == PICK_LANG_ROM) importLangRom(uri);
                else if (request >= PICK_SAVE) importSave(request - PICK_SAVE, uri);
                else if (request >= PICK_CART) importCart(request - PICK_CART, uri);
            } catch (Exception e) {
                Log.w(TAG, "file operation failed", e);
                say(tr("That didn't work: ", "No ha funcionado: ", "Fehler: ", "Échec de l’opération : ", "Operazione non riuscita: ") + e.getMessage());
            }
            progressDone();
            ui.post(() -> {
                busy = false;
                writeConfig();
                refresh();
            });
        }).start();
    }

    private String displayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {
        }
        return "file";
    }

    private static String safeName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private byte[] readAll(Uri uri) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException(tr("can't open the file", "no se puede abrir el archivo", "Datei lässt sich nicht öffnen", "impossible d’ouvrir le fichier", "impossibile aprire il file"));
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    /** Copies the ROM in as baserom.z64, fixing .n64/.v64 byte order, and checks it's US v1.0. */
    private void importRom(Uri uri) throws Exception {
        progress(tr("Checking the ROM…", "Comprobando la ROM…", "ROM wird geprüft…", "Vérification de la ROM…", "Verifica della ROM…"), -1);
        byte[] rom = readAll(uri);
        if (rom.length < 0x1000) throw new IOException(tr("that file is too small to be an N64 ROM", "ese archivo es demasiado pequeño para ser una ROM de N64", "Datei ist zu klein für eine N64-ROM", "fichier trop petit pour une ROM N64", "file troppo piccolo per una ROM N64"));
        toZ64(rom);
        String md5 = hex(MessageDigest.getInstance("MD5").digest(rom));
        if (!ROM_MD5.equals(md5)) {
            throw new IOException(tr("this isn't Pokémon Stadium (US v1.0). Its MD5 is ", "no es Pokémon Stadium (EE. UU. v1.0). Su MD5 es ", "Pokémon Stadium (US 1.0) erforderlich. MD5 der Datei: ", "ce fichier ne correspond pas à Pokémon Stadium (US v1.0). MD5 obtenu : ", "il file non è Pokémon Stadium (USA v1.0). MD5 rilevato: ")
                    + md5 + tr(", expected ", ", se esperaba ", ", erwartet: ", ", valeur attendue : ", ", previsto ") + ROM_MD5);
        }
        File out = new File(dir, "baserom.z64");
        try (OutputStream o = new FileOutputStream(out)) {
            o.write(rom);
        }
        try (PrintWriter w = new PrintWriter(new FileOutputStream(new File(dir, "rom.cfg")))) {
            w.println(out.getAbsolutePath());
        }
        say(tr("ROM ready.", "ROM lista.", "ROM bereit.", "ROM prête.", "ROM pronta."));
    }

    /** Fixes .n64/.v64 byte order in place so the ROM reads as .z64. */
    private static void toZ64(byte[] rom) {
        int b0 = rom[0] & 0xFF, b1 = rom[1] & 0xFF;
        if (b0 == 0x37 && b1 == 0x80) { // .v64: bytes swapped in pairs
            for (int i = 0; i + 1 < rom.length; i += 2) { byte t = rom[i]; rom[i] = rom[i + 1]; rom[i + 1] = t; }
        } else if (b0 == 0x40 && b1 == 0x12) { // .n64: little-endian words
            for (int i = 0; i + 3 < rom.length; i += 4) {
                byte t0 = rom[i], t1 = rom[i + 1];
                rom[i] = rom[i + 3]; rom[i + 1] = rom[i + 2]; rom[i + 2] = t1; rom[i + 3] = t0;
            }
        }
    }

    /**
     * Copies in the German, Spanish, French or Italian Pokémon Stadium the game takes its text from
     * (language.cpp), and switches the language to match it. Game code NPOS = Spain,
     * NPOF = France, NPOD = Germany, NPOI = Italy.
     */
    private void importLangRom(Uri uri) throws Exception {
        progress(tr("Checking the ROM…", "Comprobando la ROM…", "ROM wird geprüft…", "Vérification de la ROM…", "Verifica della ROM…"), -1);
        byte[] rom = readAll(uri);
        if (rom.length < 0x1000) throw new IOException(tr("that file is too small to be an N64 ROM", "ese archivo es demasiado pequeño para ser una ROM de N64", "Datei ist zu klein für eine N64-ROM", "fichier trop petit pour une ROM N64", "file troppo piccolo per una ROM N64"));
        toZ64(rom);
        String code = new String(rom, 0x3B, 4, "US-ASCII");
        String lang, expected;
        switch (code) {
            case "NPOD": lang = "de"; expected = GERMAN_MD5; break;
            case "NPOF": lang = "fr"; expected = FRENCH_MD5; break;
            case "NPOS": lang = "es"; expected = SPANISH_MD5; break;
            case "NPOI": lang = "it"; expected = ITALIAN_MD5; break;
            default:
                throw new IOException(tr("Unsupported Stadium language ROM", "ROM de idioma no compatible",
                        "Sprach-ROM nicht unterstützt", "ROM de langue non prise en charge",
                        "ROM di lingua non supportata") + " (" + code.trim() + ")");
        }
        if (!expected.equals(hex(MessageDigest.getInstance("MD5").digest(rom)))) {
            throw new IOException(tr("Language ROM checksum mismatch.", "La suma de la ROM no coincide.",
                    "Die Prüfsumme der Sprach-ROM stimmt nicht.", "La somme de contrôle de la ROM ne correspond pas.",
                    "La somma di controllo della ROM non corrisponde."));
        }
        String name = "stadium_" + lang + ".z64";
        try (OutputStream o = new FileOutputStream(new File(dir, name))) {
            o.write(rom);
        }
        cfg.put("language", lang);
        cfg.put("language_rom", name);
        cfg.put("language_rom_" + lang, name);
        Lang.set(lang);
        ui.post(() -> {
            setContentView(buildUi());
            refresh();
        });
        say(tr("Language ROM ready", "ROM de idioma lista", "Sprach-ROM bereit",
                "ROM de langue prête", "ROM di lingua pronta") + " — " + languageName(lang));
    }

    private void importCart(int player, Uri uri) throws Exception {
        byte[] gb = readAll(uri);
        if (gb.length < 0x150) throw new IOException(tr("that file is too small to be a Game Boy ROM", "ese archivo es demasiado pequeño para ser una ROM de Game Boy", "Datei ist zu klein für eine Game-Boy-ROM", "fichier trop petit pour une ROM Game Boy", "file troppo piccolo per una ROM Game Boy"));
        String title = new String(gb, 0x134, 16, "US-ASCII").replace('\0', ' ').trim();
        File carts = new File(dir, "carts");
        carts.mkdirs();
        String name = safeName(displayName(uri));
        try (OutputStream o = new FileOutputStream(new File(carts, name))) {
            o.write(gb);
        }
        cfg.put("p" + (player + 1) + "_rom", "carts/" + name);
        say(tr("Player " + (player + 1) + " cart: " + title + ". Choose its save next (or play with an empty one).",
                "Cartucho del jugador " + (player + 1) + ": " + title + ". Ahora elige su partida (o juega con una vacía).", "Modul von Spieler " + (player + 1) + ": " + title + ". Wähle einen Spielstand oder beginne ein neues Spiel.", "Cartouche du joueur " + (player + 1) + " : " + title + ". Choisissez une sauvegarde ou jouez avec une sauvegarde vierge.", "Cartuccia del giocatore " + (player + 1) + ": " + title + ". Scegli un salvataggio o inizia con uno vuoto."));
    }

    /**
     * Links the player's save: keeps permission to write to the original file and
     * makes the working copy the game plays from (SaveSync writes changes back).
     * A working copy already there with that name is kept as a dated backup first.
     */
    private void importSave(int player, Uri uri) throws Exception {
        boolean writable = true;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException e) {
            writable = false;
        }
        byte[] sav = readAll(uri);
        File carts = new File(dir, "carts");
        carts.mkdirs();
        String name = safeName(displayName(uri));
        File out = new File(carts, name);
        if (out.exists()) {
            File backups = new File(dir, "saves/backups");
            backups.mkdirs();
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new java.util.Date());
            copy(out, new File(backups, name + "." + stamp));
        }
        try (OutputStream o = new FileOutputStream(out)) {
            o.write(sav);
        }
        cfg.put("p" + (player + 1) + "_save", "carts/" + name);
        if (writable) {
            cfg.put("p" + (player + 1) + "_save_uri", uri.toString());
            SaveSync.markInSync(dir, player + 1, sav);
            say(tr("Player " + (player + 1) + " save linked: " + name + ". Changes in Stadium are saved straight to it.",
                    "Partida del jugador " + (player + 1) + " vinculada: " + name + ". Los cambios en Stadium se guardan directamente en ella.", "Spieler " + (player + 1) + ": " + name + " verknüpft. Stadium speichert direkt in dieser Datei.", "Sauvegarde liée au joueur " + (player + 1) + " : " + name + ". Stadium y enregistre directement les modifications.", "Salvataggio collegato al giocatore " + (player + 1) + ": " + name + ". Stadium salva le modifiche direttamente nel file."));
        } else {
            cfg.remove("p" + (player + 1) + "_save_uri");
            say(tr("Player " + (player + 1) + " save: " + name + ". That location doesn't allow writing, so changes stay in "
                    + "Stadium's copy. Move the save to a folder like Documents and choose it again.",
                    "Partida del jugador " + (player + 1) + ": " + name + ". Esa ubicación no permite escribir, así que los cambios se "
                    + "quedan en la copia de Stadium. Mueve la partida a una carpeta como Documentos y elígela otra vez.", "Spieler " + (player + 1) + ": " + name + " ist schreibgeschützt. Änderungen bleiben in der App. Verschiebe die Datei in den Dokumente-Ordner und wähle sie erneut aus.", "Sauvegarde du joueur " + (player + 1) + " : " + name + ". Écriture impossible à cet emplacement. Les modifications restent dans la copie de Stadium. Déplacez le fichier dans Documents et sélectionnez-le à nouveau.", "Salvataggio del giocatore " + (player + 1) + ": " + name + ". Non è possibile scrivere in questa posizione. Le modifiche restano nella copia di Stadium. Sposta il file in Documenti e selezionalo di nuovo."));
        }
    }

    private static void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format(Locale.US, "%02x", x & 0xFF));
        return s.toString();
    }

    // ---- Save backups -------------------------------------------------------

    private Button saveNow, restore;
    private TextView backupResult;

    private void chooseBackupFolder() {
        if (!busy) startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_BACKUP_DIR);
    }

    private String backupTitle() { return tr("Back up now", "Guardar copia", "Jetzt sichern", "Sauvegarder", "Esegui backup"); }
    private String restoreTitle() { return tr("Restore", "Restaurar", "Wiederherstellen", "Restaurer", "Ripristina"); }

    private void automaticBackup() {
        Map<String,String> snapshot = new LinkedHashMap<>(cfg);
        if (snapshot.containsKey("backup_tree")) new Thread(() -> backupSaves(snapshot)).start();
    }

    // Serialize the startup copy, Play and manual operations, including across activity recreation.
    private static final Object BACKUP_LOCK = new Object();

    private void backupSaves(Map<String,String> snapshot) {
        String tree = snapshot.get("backup_tree");
        if (tree == null || tree.isEmpty()) return;
        synchronized (BACKUP_LOCK) {
            StringBuilder result = new StringBuilder();
            boolean failed = false;
            try {
                SaveBackups backups = new SaveBackups(this, tree);
                for (int player = 0; player <= 2; player++) {
                    File file = SaveBackups.local(dir, snapshot, player);
                    if (file != null && file.isFile()) {
                        try {
                            String verified = backups.save(file, player);
                            result.append("\n✓ ").append(verified);
                        } catch (IOException | SecurityException e) {
                            failed = true;
                            result.append("\n✗ ").append(file.getName()).append(" — ").append(e.getMessage());
                        }
                    }
                }
                if (failed) {
                    result.insert(0, tr("Backup incomplete", "Copia incompleta", "Sicherung unvollständig", "Copie incomplète", "Backup incompleto"));
                } else if (result.length() == 0) {
                    result.append(tr("No local saves yet.", "Todavía no hay partidas locales.", "Noch keine lokalen Spielstände.", "Aucune sauvegarde locale.", "Nessun salvataggio locale."));
                } else {
                    String now = new java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new java.util.Date());
                    result.insert(0, tr("Verified at ", "Verificado a las ", "Geprüft um ", "Vérifié à ", "Verificato alle ") + now);
                }
            } catch (Exception e) {
                Log.w(TAG, "save backup failed", e);
                result.insert(0, tr("Backup failed — ", "Error de copia — ", "Sicherung fehlgeschlagen — ", "Échec de la copie — ", "Backup non riuscito — ") + e.getMessage());
            }
            ui.post(() -> {
                if (tree.equals(cfg.get("backup_tree"))) backupResult.setText(result.toString());
            });
        }
    }

    private interface BackupJob { Runnable run() throws Exception; }

    private void backupJob(String title, BackupJob job) {
        if (busy) return;
        busy = true;
        refresh();
        progress(title + "…", -1);
        new Thread(() -> {
            Runnable done;
            try {
                synchronized (BACKUP_LOCK) { done = job.run(); }
            } catch (Exception e) {
                Log.w(TAG, title, e);
                done = () -> backupResult.setText(title + tr(" failed — ", " falló — ", " fehlgeschlagen — ", " a échoué — ", " non riuscito — ") + e.getMessage());
            }
            Runnable callback = done;
            progressDone();
            ui.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                busy = false;
                refresh();
                if (callback != null) callback.run();
            });
        }).start();
    }

    private void backupNow() {
        Map<String,String> snapshot = new LinkedHashMap<>(cfg);
        backupJob(backupTitle(), () -> { backupSaves(snapshot); return null; });
    }

    private android.app.AlertDialog.Builder backupDialog() {
        return new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                .setNegativeButton(android.R.string.cancel, null);
    }

    private void chooseRestore() {
        String tree = cfg.get("backup_tree");
        backupJob(restoreTitle(), () -> {
            SaveBackups backups = new SaveBackups(this, tree);
            return () -> {
                if (backups.entries.isEmpty()) {
                    backupResult.setText(tr("No backups in this folder.", "No hay copias en esta carpeta.",
                            "Keine Sicherungen in diesem Ordner.", "Aucune copie dans ce dossier.", "Nessun backup in questa cartella."));
                    return;
                }
                String[] items = new String[backups.entries.size()];
                for (int i = 0; i < items.length; i++) items[i] = backups.entries.get(i).label();
                backupDialog().setTitle(restoreTitle()).setItems(items, (dialog, index) -> {
                    SaveBackups.Entry entry = backups.entries.get(index);
                    if (entry.stadium()) confirmRestore(backups, entry, 0);
                    else backupDialog().setTitle(entry.name).setItems(new String[]{
                            tr("Player 1", "Jugador 1", "Spieler 1", "Joueur 1", "Giocatore 1"), tr("Player 2", "Jugador 2", "Spieler 2", "Joueur 2", "Giocatore 2")},
                            (d, p) -> confirmRestore(backups, entry, p + 1)).show();
                }).show();
            };
        });
    }

    private void confirmRestore(SaveBackups backups, SaveBackups.Entry entry, int player) {
        String target = player == 0 ? "Pokémon Stadium" : tr("Player ", "Jugador ", "Spieler ", "Joueur ", "Giocatore ") + player;
        String note = player == 0
                ? tr("Replace the Stadium save? The current save will be backed up first.",
                     "¿Reemplazar la partida de Stadium? Se guardará una copia de la actual.",
                     "Stadium-Spielstand ersetzen? Der aktuelle Stand wird vorher gesichert.", "Remplacer la sauvegarde de Stadium ? Une copie de la sauvegarde actuelle sera créée au préalable.", "Sostituire il salvataggio di Stadium? Prima verrà creata una copia di sicurezza del salvataggio attuale.")
                : tr("Use a separate local copy for this player? This removes the current save link. The original file stays unchanged.",
                     "¿Usar una copia local para este jugador? Se eliminará el vínculo actual sin modificar el original.",
                     "Eine separate lokale Kopie für diesen Spieler verwenden? Die bisherige Verknüpfung wird gelöst. Die Originaldatei bleibt unverändert.", "Utiliser une copie locale distincte pour ce joueur ? Le lien actuel sera supprimé. Le fichier d’origine restera intact.", "Usare una copia locale separata per questo giocatore? Il collegamento attuale verrà rimosso. Il file originale resterà invariato.");
        if (entry.hash == null) note += "\n\n" + tr("Older backup without a checksum.",
                "Copia antigua sin suma de verificación.", "Ältere Sicherung ohne Prüfsumme.", "Ancienne copie sans somme de contrôle.", "Vecchio backup senza somma di controllo.");
        backupDialog().setTitle(restoreTitle() + " — " + target)
                .setMessage(entry.label() + "\n\n" + note)
                .setPositiveButton(restoreTitle(), (d, w) -> restoreSave(backups, entry, player)).show();
    }

    private void restoreSave(SaveBackups backups, SaveBackups.Entry entry, int player) {
        File current = SaveBackups.local(dir, cfg, player);
        backupJob(restoreTitle(), () -> {
            byte[] data = backups.read(entry);
            if (current != null && current.exists()) backups.save(current, player);
            File temp = SaveBackups.install(dir, player, data);
            return () -> {
                if (player != 0) {
                    String key = "p" + player + "_save";
                    Map<String,String> before = new LinkedHashMap<>(cfg);
                    cfg.remove(key + "_uri");
                    cfg.put(key, "carts/" + temp.getName());
                    if (!writeConfig()) {
                        cfg.clear();
                        cfg.putAll(before);
                        temp.delete();
                        backupResult.setText(tr("Restore failed", "Error de restauración", "Wiederherstellung fehlgeschlagen", "Échec de la restauration", "Ripristino non riuscito"));
                        return;
                    }
                    refresh();
                }
                backupResult.setText(tr("Restored — ", "Restaurado — ", "Wiederhergestellt — ", "Sauvegarde restaurée — ", "Ripristinato — ") + entry.label());
            };
        });
    }

    // ---- Progress window ----------------------------------------------------

    // A window over the launcher for long jobs (update download and install,
    // ROM check), so it never looks like nothing is happening.
    private android.app.AlertDialog progressDialog;
    private TextView progressText;
    private android.widget.ProgressBar progressBar;

    /** Shows or updates the progress window. percent < 0 shows a spinning bar. Safe from any thread. */
    private void progress(String text, int percent) {
        ui.post(() -> {
            if (progressDialog == null) {
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(24), dp(20), dp(24), dp(20));
                progressText = text("", 17, Color.WHITE, false);
                box.addView(progressText);
                progressBar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                progressBar.setMax(100);
                box.addView(progressBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(24)));
                progressDialog = new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
                        .setView(box).setCancelable(false).create();
                progressDialog.show();
            }
            progressText.setText(text);
            progressBar.setIndeterminate(percent < 0);
            if (percent >= 0) progressBar.setProgress(percent);
        });
    }

    private void progressDone() {
        ui.post(() -> {
            if (progressDialog != null) {
                progressDialog.dismiss();
                progressDialog = null;
            }
        });
    }

    // ---- Updates ------------------------------------------------------------

    private int versionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Looks for an Android build newer than this one among the fork's GitHub releases. */
    private void checkForUpdate() {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(RELEASES_URL).openConnection();
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "StadiumRecomp-Android");
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            String body;
            try (InputStream in = c.getInputStream()) {
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[1 << 14];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                body = out.toString("UTF-8");
            }
            org.json.JSONArray releases = new org.json.JSONArray(body);
            int best = versionCode();
            String url = null, name = null;
            for (int i = 0; i < releases.length(); i++) {
                org.json.JSONObject r = releases.getJSONObject(i);
                if (r.optBoolean("draft")) continue;
                org.json.JSONArray assets = r.optJSONArray("assets");
                for (int a = 0; assets != null && a < assets.length(); a++) {
                    org.json.JSONObject asset = assets.getJSONObject(a);
                    java.util.regex.Matcher m = APK_NAME.matcher(asset.optString("name"));
                    if (m.matches() && Integer.parseInt(m.group(1)) > best) {
                        best = Integer.parseInt(m.group(1));
                        url = asset.optString("browser_download_url");
                        name = r.optString("name", r.optString("tag_name"));
                    }
                }
            }
            Log.i(TAG, "update check: installed " + versionCode() + ", newest " + best);
            if (url != null) {
                final String u = url, n = name;
                ui.post(() -> {
                    updateUrl = u;
                    updateName = n;
                    updateButton.setText(tr("Update available: ", "Actualización disponible: ", "Update verfügbar: ", "Mise à jour disponible : ", "Aggiornamento disponibile: ") + n + tr(" (download and install)", " (descargar e instalar)", " (herunterladen und installieren)", " (télécharger et installer)", " (scarica e installa)"));
                    updateButton.setVisibility(View.VISIBLE);
                });
            }
        } catch (Exception e) {
            Log.i(TAG, "update check failed: " + e); // offline, rate-limited, ...: try next time
        }
    }

    /** Downloads the new APK and hands it to Android's installer, which asks the player to confirm. */
    private void startUpdate() {
        if (busy || updateUrl == null) return;
        busy = true;
        refresh();
        progress(tr("Connecting to GitHub…", "Conectando con GitHub…", "Verbindung zu GitHub…", "Connexion à GitHub…", "Connessione a GitHub…"), -1);
        new Thread(() -> {
            File apk = new File(getExternalCacheDir(), "update.apk");
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(updateUrl).openConnection();
                c.setRequestProperty("User-Agent", "StadiumRecomp-Android");
                long total = c.getContentLengthLong();
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(apk)) {
                    byte[] buf = new byte[1 << 16];
                    long done = 0;
                    int shownPercent = -1;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        int percent = total > 0 ? (int) (done * 100 / total) : -1;
                        if (percent != shownPercent || total <= 0 && (done & ((4 << 20) - 1)) < n) {
                            shownPercent = percent;
                            progress(String.format(Locale.US, tr("Downloading %s\n%d of %s MB", "Descargando %s\n%d de %s MB", "Download von %s\n%d von %s MB", "Téléchargement de %s\n%d sur %s Mo", "Download di %s\n%d di %s MB"), updateName, done >> 20,
                                    total > 0 ? String.valueOf(total >> 20) : "?"), percent);
                        }
                    }
                }
                progress(tr("Preparing the update…", "Preparando la actualización…", "Update wird vorbereitet…", "Préparation de la mise à jour…", "Preparazione dell’aggiornamento…"), 0);
                android.content.pm.PackageInstaller installer = getPackageManager().getPackageInstaller();
                android.content.pm.PackageInstaller.SessionParams params = new android.content.pm.PackageInstaller.SessionParams(
                        android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(getPackageName());
                int id = installer.createSession(params);
                try (android.content.pm.PackageInstaller.Session session = installer.openSession(id)) {
                    try (InputStream in = new FileInputStream(apk); OutputStream out = session.openWrite("update.apk", 0, apk.length())) {
                        byte[] buf = new byte[1 << 16];
                        long done = 0;
                        int shownPercent = -1, n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                            done += n;
                            int percent = (int) (done * 100 / Math.max(1, apk.length()));
                            if (percent != shownPercent) {
                                shownPercent = percent;
                                progress(tr("Preparing the update…", "Preparando la actualización…", "Update wird vorbereitet…", "Préparation de la mise à jour…", "Preparazione dell’aggiornamento…"), percent);
                            }
                        }
                        progress(tr("Finishing up…", "Terminando…", "Fast fertig…", "Finalisation…", "Completamento…"), -1);
                        session.fsync(out);
                    }
                    progress(tr("Android is checking the update.\nConfirm when it asks; this can take a minute.",
                            "Android está comprobando la actualización.\nConfirma cuando te lo pida; puede tardar un minuto.", "Android prüft das Update.\nBestätige die Nachfrage. Das kann kurz dauern.", "Android vérifie la mise à jour.\nConfirmez lorsque le message apparaît. Cela peut prendre une minute.", "Android sta verificando l’aggiornamento.\nConferma quando richiesto. Potrebbe volerci un minuto."), -1);
                    Intent status = new Intent(this, LauncherActivity.class).setAction(ACTION_INSTALL_STATUS);
                    android.app.PendingIntent pending = android.app.PendingIntent.getActivity(this, 0, status,
                            android.app.PendingIntent.FLAG_MUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
                    session.commit(pending.getIntentSender());
                }
            } catch (Exception e) {
                Log.w(TAG, "update failed", e);
                progressDone();
                say(tr("Update failed: ", "Falló la actualización: ", "Update fehlgeschlagen: ", "Échec de la mise à jour : ", "Aggiornamento non riuscito: ") + e.getMessage());
                ui.post(() -> {
                    busy = false;
                    refresh();
                });
            }
        }).start();
    }

    private void onInstallStatus(Intent intent) {
        int status = intent.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -999);
        if (status == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
            progress(tr("Confirm the update in Android's prompt.\nWhen it's installed, open Stadium Recomp again.",
                    "Confirma la actualización en el aviso de Android.\nCuando esté instalada, vuelve a abrir Stadium Recomp.", "Bestätige das Update in Android.\nÖffne Stadium Recomp nach der Installation erneut.", "Confirmez la mise à jour dans la fenêtre Android.\nAprès l’installation, relancez Stadium Recomp.", "Conferma l’aggiornamento nella finestra di Android.\nDopo l’installazione riapri Stadium Recomp."), -1);
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) startActivity(confirm);
            return;
        }
        progressDone();
        busy = false;
        refresh();
        if (status != android.content.pm.PackageInstaller.STATUS_SUCCESS) {
            say(tr("Update not installed: ", "Actualización no instalada: ", "Update nicht installiert: ", "Mise à jour non installée : ", "Aggiornamento non installato: ") + intent.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE));
        }
    }

    // ---- Second screen ------------------------------------------------------

    /** The bottom screen shows the dimmed logo while the launcher is open. */
    private void showPanel() {
        DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        Display[] displays = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION);
        if (displays.length == 0 || panel != null || romFile() == null) return;
        try {
            System.loadLibrary("SDL2");
            System.loadLibrary("PokemonStadiumRecomp");
            BattlePanel.nativeSetDataDir(dir.getAbsolutePath());
            panel = new BattlePanel(this, displays[0]);
            panel.show();
        } catch (Throwable t) {
            Log.w(TAG, "launcher panel not shown", t);
            panel = null;
        }
    }

    /** Centres a fixed-width column in the scroll view. */
    private static final class FrameLayoutCompat {
        static void center(ScrollView scroll, LinearLayout column, int maxWidth) {
            android.widget.FrameLayout frame = new android.widget.FrameLayout(scroll.getContext());
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(maxWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            frame.addView(column, lp);
            scroll.addView(frame);
        }
    }
}
