# Stadium4x • Linux and Windows

## Linux – Deutsch

1. Entpacke das Linux-Archiv außerhalb von `~/Stadium4x`. Öffne im entpackten Ordner ein Terminal und starte `./Stadium4x.sh`.
2. Wähle **1** Deutsch, **2** Englisch, **4** Französisch, **5** Spanisch oder **6** Italienisch. Wähle zuerst die US-ROM v1.0, danach ggf. die Sprach-ROM. Ohne Zenity gibst du die Dateipfade im Terminal ein.
3. Öffne in chaiNNer 0.26.1 mit PyTorch nacheinander die vier Workflows in `~/Stadium4x`. Lass den Projektordner am selben Ort. Sichere und verschiebe ihn vor einem neuen Export.
4. Starte `./Stadium4x.sh` erneut und wähle **3**. Importiere die HTC-Datei aus `~/Stadium4x` auf Android.

Du brauchst Python ab 3.11. Für Debian 13 x86-64 mit Python 3.13 liegt Pillow bei. Falls nötig, installiere unter Debian/Ubuntu `sudo apt install python3-pil zenity`. Die beiden Modelle sind enthalten. chaiNNer und PyTorch installierst du separat.

## Linux – English

Extract the Linux archive outside `~/Stadium4x`. Run `./Stadium4x.sh` from the extracted directory in a terminal. Python 3.11+ and Pillow are required. The Linux x86-64 archive bundles Pillow for CPython 3.13. On Debian/Ubuntu use `sudo apt install python3-pil zenity` if needed. Zenity is optional. Without it, enter ROM paths in the terminal.

Choose **1** for German, **2** for English, **4** for French, **5** for Spanish or **6** for Italian. Select US v1.0 first, then the regional ROM if prompted. Install chaiNNer 0.26.1 and its PyTorch dependency separately. Run workflows 01–04 in `~/Stadium4x` in order. Both models are included. Keep the project in place until finished. Run the launcher again and choose **3** to build the HTC file in `~/Stadium4x`. Move the project before exporting a different language.

For a custom project directory, use the same path for both steps.

```sh
./Stadium4x.sh export --us USA.z64 --de Germany.z64 --folder ~/Stadium4x-DE
./Stadium4x.sh build --folder ~/Stadium4x-DE
```

## Windows 11 x64

### Deutsch

Der Builder erzeugt aus deinen eigenen ROMs einen lokalen Arbeitsordner und aus den fertigen PNGs ein HD-Texturpaket für den Android-Fork. Das Windows-Paket enthält die Laufzeit und zwei KI-Modelle. Es enthält keine ROMs, Spielgrafiken oder fertigen HTC-Pakete.

1. Entpacke die ganze ZIP zum Beispiel in Downloads. Starte `Stadium4x.cmd` aus dem entpackten Ordner. Den Builder selbst bitte außerhalb von `C:\Stadium4x` lassen. Verschiebe einen vorhandenen Arbeitsordner vorher an einen sicheren Ort.
2. Wähle **1** für Deutsch, **4** für Französisch, **5** für Spanisch oder **6** für Italienisch. Wähle zuerst die US-ROM v1.0, danach die passende Sprach-ROM. **2** erstellt stattdessen ein US-Projekt. Unterstützt werden unkomprimierte Original-Dumps in Z64-, V64- oder N64-Bytefolge. Die ROMs bleiben unverändert. Der Builder legt `C:\Stadium4x` an. Du kannst ihn jetzt schließen.
3. Installiere [chaiNNer 0.26.1](https://github.com/chaiNNer-org/chaiNNer/releases/tag/v0.26.1) und im Dependency Manager PyTorch. Für NVIDIA CUDA verwenden. Öffne in chaiNNer die vier .chn-Dateien aus `C:\Stadium4x` nacheinander und drücke jeweils Play. Warte vor dem nächsten Durchgang auf das Ende. Die Workflows speichern automatisch unter `Output`. Für die RTX 4060 Ti sind 128er Kacheln eingestellt. FP16 ist optional.
4. Starte wieder `Stadium4x.cmd` und wähle **3**. Keine erneute ROM-Auswahl erforderlich. Das Ergebnis ist `C:\Stadium4x\Stadium-DE-4x.htc` bzw. `Stadium-US-4x.htc`. Bei Problemen findest du die betroffenen PNGs in `check-errors.txt`. Die Prüfung verlangt 4× Größe, unveränderte Dateinamen und Transparenz bei Bildern mit Alpha. Erneutes Bauen ersetzt die vorherige HTC-Datei erst nach erfolgreicher Prüfung.
5. Übertrage die HTC-Datei unverändert auf den Thor. Wähle im Android-Launcher **Einstellungen → HD-Texturen importieren (.htc)**.

Die Workflows überspringen vorhandene Ausgaben. Für einen Neustart nach einem Abbruch reicht Play. Falls du die Methode änderst, verschiebe die bisherigen Ausgaben der Gruppe zuerst aus Output. Für ein neues Projekt den ganzen Arbeitsordner sichern und verschieben.

### English

Extract the entire Windows ZIP outside `C:\Stadium4x`. Keep the builder folder intact. Run `Stadium4x.cmd`. Choose **1** for Germany, **4** for France, **5** for Spain or **6** for Italy. Select USA v1.0 first, then the regional ROM. Choose **2** for USA v1.0 only. The builder checks both byte order and SHA-1, creates the project at `C:\Stadium4x` and refuses to overwrite a nonempty directory. Keep the project files together.

Install [chaiNNer 0.26.1](https://github.com/chaiNNer-org/chaiNNer/releases/tag/v0.26.1) and PyTorch through its dependency manager. Use CUDA on NVIDIA cards. Run the four workflows in order, one at a time. Leave the file names, scale and output directories unchanged. Existing files are skipped on restart. If a PNG needs to be regenerated, move that output out of the way first.

| Workflow | PNGs | Method |
| --- | ---: | --- |
| 01-Modelle | 2723 | TextureDAT2 • models, arenas and effects |
| 02-Menues | 278 | TextureDAT2 • menus and labels |
| 03-Illustrationen | 107 | Siax • backgrounds, portraits and banners |
| 04-Symbole | 152 | Lanczos • Pokémon icons |

Run the same launcher again and choose **3**. The builder checks the 4× PNGs, writes a temporary cache and verifies every record before replacing the output. Import the resulting `.htc` from the project root using **Settings → Import HD textures (.htc)** on Android. No APK rebuild is required.

### Coverage and format

The indexed layout targets the US v1.0 game code. It covers 3,260 source PNGs and 12,030 legacy RGBA8 cache records. Coverage is partial. Some images share a Rice key, some only contribute tiles and some have no usable replacement. The renderer falls back to original artwork for unmatched keys.

The layout contains ROM offsets, image formats, dimensions, tile coordinates and US Rice keys. Each tile lists the source PNG, x, y, width and height in original pixels. It includes offsets for PERS-SZP/Yay0 archives, indexed palettes and JPEG streams. Precomputed keys cover the US game's decoded JPEG blocks. Changing a layout requires a fresh export.

### Models and source setup

The portable ZIP contains the following unmodified weights under shorter file names. For a source checkout, use Python 3.13 with Pillow 13 and put these files under `Models` next to `builder.py`. The builder verifies both SHA-256 values before copying.

- [4xTextureDAT2_otf](https://github.com/Phhofm/models/releases/tag/4xTextureDAT2_otf) by Philip Hofmann (Helaman), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Use the SafeTensors file as `TextureDAT2.safetensors`.
- [4x NMKD Siax CX](https://openmodeldb.info/models/4x-NMKD-Siax-CX) by Nmkd, [WTFPL](https://www.wtfpl.net/txt/copying/). Use the PyTorch file as `Siax.pth`.

The CLI also supports a custom project directory. Keep it at the same path while running chaiNNer.

```text
python builder.py export --us USA.z64 --de Germany.z64 --folder C:\Stadium4x
python builder.py build --folder C:\Stadium4x
```

Replace `--de Germany.z64` with `--fr France.z64`, `--es Spain.z64` or `--it Italy.z64` for another language. Omit the regional option for the US project. The tool works offline and needs no ROM access during the build stage.
