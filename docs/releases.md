# X3 Plus lokal aktualisieren

Führe die Befehle im Terminal im Hauptverzeichnis des Repos aus.
Du brauchst die in der [README](../README.md) beschriebene Toolchain
und Python 3. Der Projektor kann offline bleiben.

## Einmalige Einrichtung auf dem Mac

1. Starte `python3 x3/release.py --init`. Gib das neue Passwort direkt
   in der Eingabeaufforderung von keytool ein. Das Skript legt einen
   PKCS12-Schlüsselspeicher im Ordner „X3 Plus“ unter „Application Support“
   deiner Benutzerbibliothek an.
2. Sichere den Schlüsselspeicher außerhalb des Macs und bewahre das
   Passwort getrennt auf. Ohne diesen Schlüssel kannst du die installierte
   App künftig nicht mehr direkt aktualisieren.
3. Stecke den USB-Stick SANDISK ein und starte `python3 x3/release.py`.
   Gib das Passwort am Terminal ein. Der erste Release heißt 0.5.
4. Stelle am X3 über X3 Startmenü „Default Launcher“ ein. Entferne nur
   die bisherige X3-Plus-Testversion. Installiere X3-Plus.apk vom Stick
   und wähle X3 Plus wieder als Start-App. Stelle die Home-Verzögerung
   bei Bedarf neu ein.

## Weitere Releases

Committe die Änderungen. Führe mit eingestecktem Stick erneut
`python3 x3/release.py` aus. Öffne die APK am X3 und bestätige das Update.
Wenn Android eine Deinstallation verlangt, brich ab und prüfe die Signatur.

Das Skript prüft Paketname, Version, APK-Signatur und ab dem zweiten
Release den Zertifikatsfingerabdruck des vorigen Git-Tags. Es ersetzt nur
`X3-Plus.apk` nach dem Bytevergleich und wirft den Stick aus. Bei einem
Fehler vor dem Auswerfen bleibt der Stick möglicherweise eingehängt.

Mit `--build-only` entfällt der USB-Schritt. Auch dieser Aufruf erzeugt
einen Release. Die APK liegt unter `build/releases/`. Derselbe Commit
verwendet dieselbe Version erneut. Der nächste veröffentlichte Commit
bekommt die nächste Nummer, auch bei reinen Dokumentationsänderungen.

Der erste lokale Tag heißt `x3-v0.5`. Der Tag enthält den öffentlichen
Zertifikatsfingerabdruck. Sichere die Release-Historie mit
`git push --follow-tags origin main`. Vor dem Wechsel auf einen anderen
Mac alle Tags holen und denselben Schlüssel wiederherstellen.
Nur von einem vollständigen Checkout mit aktueller Historie veröffentlichen.

## Prüfung am Gerät

Beim ersten Update von 0.5 auf 0.6 prüfen, ob der Installer das Update
akzeptiert und Home-Verzögerung sowie Start-App nach dem Neustart erhalten
bleiben. Die lokale Prüfung ersetzt diesen Gerätetest nicht.

Die Tests laufen mit `python3 -B -m unittest x3.test_release`.
