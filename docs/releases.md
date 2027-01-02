# X3 Plus über GitHub Actions veröffentlichen

Bei Pushes auf main und bei Pull Requests prüft GitHub Actions X3 Plus
und die getrennte Vorschau. Erst ein Release-Tag wie `v1.0.0` startet die
Signierung für ein reguläres Update und die Veröffentlichung auf GitHub.

## Release Candidate lokal prüfen

Im Projektverzeichnis mit Java 17, Android-Plattform 28, Android Build
Tools und Python 3 ausführen. Für die zweite Prüfung braucht der Rechner
Maven und beim ersten Lauf Zugriff auf die Paketquellen. Die App auf dem
Projektor braucht dafür kein Netz.

```sh
bash tools/check-x3.sh
bash tools/tests/android/run.sh
```

Der erste Befehl prüft die Versionslogik und die Java-Tests. Er baut beide
Pakete und kontrolliert unter anderem Android-Version, Berechtigungen und
TV-Startpunkt. Der zweite Befehl testet beide Varianten mit Robolectric
unter Android 9. Die gerenderten Ansichten liegen unter `build/rc-ui/`.
Die Tests simulieren die HiSilicon-Schnittstelle. Bild, Ton und Optik
brauchen den [Test am Projektor](offline.md#abnahme-für-x3-plus-10).

| Datei | Zweck |
|---|---|
| `build/preview/X3-Vorschau.apk` | Testsignierte App `de.lokal.x3preview`. Im Dateimanager neben X3 Plus installieren. |
| `build/release/aligned.apk` | Unsigniertes X3 Plus `de.lokal.plus` zur Prüfung. Nicht auf den Stick kopieren. |

Die Vorschau speichert Einstellungen und Sicherungen getrennt von
X3 Plus. Ein neuer Build kann eine andere Testsignatur haben.
Für die Abnahme dieselbe APK aufheben. Unter **Extras** steht in der
Vorschau **Beenden**. Das signierte USB-Update lässt sich nur in X3 Plus
testen.

`1.0.0-rc.1` hat den Android-Versionscode `999001`. Der spätere Tag
`v1.0.0` ergibt `1000000`. Mit `bash tools/check-x3.sh v1.0.0` lässt sich
der spätere Build lokal ohne Veröffentlichung prüfen. Das ersetzt die
unsignierte APK im Build-Ordner. Für den RC danach erneut den ersten
Befehl ohne Tag ausführen. Das Release-Skript akzeptiert nur numerische
Versionen mit drei Teilen.

## Einmal am Mac einrichten

Im Hauptverzeichnis des Repos mit der Toolchain aus der README und einer
angemeldeten GitHub CLI arbeiten. Nur Personen mit vertrauenswürdigem
Schreibzugriff zulassen. Änderungen an Workflows können auf Repository
Secrets zugreifen. Der Schlüssel liegt nach der Einrichtung auch bei GitHub.

1. Nur für einen neuen Schlüssel `python3 x3/release.py --init` starten.
   Ein starkes Passwort im Terminal wählen. Bei vorhandenem Schlüssel aus
   der lokalen Einrichtung diesen Schritt überspringen.
2. Den PKCS12-Speicher im Ordner „X3 Plus“ der Benutzerbibliothek unter
   „Application Support“ sichern. Passwort getrennt aufbewahren. Bei einem
   Rechnerwechsel das Original wiederherstellen, keinen Ersatz erzeugen.
3. `python3 x3/release.py --setup` ausführen. Für die Zertifikatsprüfung
   und für die GitHub-Abfrage dasselbe Passwort eingeben. Die CLI richtet
   die Secrets `X3_KEYSTORE_BASE64` und `X3_STORE_PASSWORD` sowie die
   Variable `X3_CERT_SHA256` ein. Sie speichert den öffentlichen Fingerabdruck
   zusätzlich lokal für die USB-Prüfung. Das Kommando ersetzt vorhandene
   GitHub-Werte. Nur mit dem ursprünglichen Schlüssel erneut ausführen.

## Release erstellen

Nach grünem Build auf main den geprüften Commit markieren und den Tag
pushen. Die Version immer erhöhen. Für spätere Releases beide Befehle
anpassen.

```sh
git tag v0.5.0
git push origin refs/tags/v0.5.0
```

Der Android-Versionscode ist Major × 1 000 000 + Minor × 1 000 + Patch.
Die erste Version 0.5.0 erhält 5000. Minor und Patch dürfen je höchstens
999 sein. Die Entwicklungsversion aus dem lokalen Build dient nur zum Testen.

## Auf den Stick kopieren

Nach erfolgreicher Veröffentlichung SANDISK einstecken und
`python3 x3/release.py` ausführen. Das Skript lädt das neueste Release,
prüft Prüfsumme, Paketname, Version, Signatur und lokalen Fingerabdruck.
Erst nach einem Bytevergleich ersetzt es X3-Plus.apk und wirft den Stick aus.
Bei Fehlern den Stick vor dem Abziehen manuell auswerfen.

Beim Wechsel von 0.4 zuerst in X3 Startmenü „Default Launcher“ auswählen.
Nur die alte X3-Plus-Version entfernen, die neue installieren und als
Start-App auswählen. Bei späteren Updates die APK direkt öffnen. Falls
Android eine Deinstallation verlangt, abbrechen und die Signatur prüfen.
Beim ersten Update Home-Verzögerung und Start-App nach Neustart prüfen.

Lokale Tests laufen mit `python3 -B -m unittest x3.test_release`.

## Update über die Fernbedienung ab 0.6.0

Für den Wechsel von 0.5.0 auf 0.6.0 öffne unter USB die Datei
`X3-Plus.apk` und bestätige das Update. Lass X3 Plus installiert.

In X3 Plus 1.0 öffne **Extras → Update**. Auf der früheren Startseite
ab 0.6.0 drücke auf USB oder HDMI die Pfeiltaste nach oben und wähle
„Update“. Erlaube den Speicherzugriff. X3 Plus sucht im Hauptordner
des Sticks nach `X3-Plus.apk` und prüft Paketname, Signatur und Versionscode
einer lokalen Kopie. Nur eine neuere Version mit passender Signatur kommt
infrage. Falls Android nach der Installationsquelle fragt, erlaube X3 Plus
das Installieren und kehre zurück. Bestätige das Update im Android-Installer.

Falls das Menü auf dem X3 fehlt, öffne die APK wie bisher im USB-Dateimanager.
Der Test auf dem Projektor steht noch aus.
