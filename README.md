# Stadt der Zeitalter

Gemütliches Städtebau-Spiel fürs Handy, von der Steinzeit bis in die Zukunft.

- `index.html`: das Spiel (Quelle)
- `app/`: fertige Offline-Version, die sich die Android-App als Update holt
- `android/`: die Android-App
- `vendor/`: three.js (MIT), Schriften Lilita One und Nunito (OFL)

## Update herausgeben
1. `index.html` ändern
2. `python3 release.py N` mit einer höheren Nummer als in `app/version.json`
3. Auf `main` pushen. Die Apps laden das Update beim nächsten Start.

Das Repository muss öffentlich sein, sonst finden die Apps keine Updates.

## App neu bauen
`android/key.jks` ablegen (nicht im Repository, niemals hochladen), `versionCode` im Manifest erhöhen, dann `android/build.sh`.
Pakete unter Ubuntu: `aapt apksigner zipalign dalvik-exchange libandroid-23-java`
