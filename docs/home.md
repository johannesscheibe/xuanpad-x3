# X3 Home 0.1

X3 Home öffnet den vorhandenen USB-Dateimanager und die Projektoreinstellungen.
Die App braucht keine Berechtigungen. Die beiden Hersteller-Apps behalten
ihre bisherigen Rechte. X3 Home ersetzt weder den Startbildschirm noch
die Netzwerksperre.

## Installation

1. Erstelle die APK auf dem Mac mit `bash tools/build.sh home`.
   Prüfe die Berechtigungen und Starteinträge mit `bash tools/home/check.sh`.
   Kopiere `build/home/X3-Home.apk` auf einen USB-Stick ohne Firmwaredateien.
   Lege ein bekanntes Testvideo dazu.
2. Starte den zusammengebauten Projektor offline. Stecke den Stick erst
   nach dem Start ein. Öffne die APK im Dateimanager und installiere sie
   über den normalen Android-Dialog. Falls die Installation gesperrt ist,
   halte die Meldung fest und brich ab.
3. Öffne X3 Home im App-Menü. Lass den bisherigen Launcher aktiviert.

## Test mit der Fernbedienung

Am 28.12.2026 ließ sich X3 Home 0.1 auf dem X3 installieren. Beide
Kacheln öffneten das jeweilige Menü. Zurück führte aus beiden Menüs zu
X3 Home. Home öffnete die Herstelleroberfläche. Nach dem Neustart blieb
X3 Home installiert und erreichbar. Ob die Videowiedergabe funktioniert
und die Auswahl nach der Rückkehr erhalten bleibt, ist noch offen.

| Aktion | Erwartung |
|---|---|
| Mit den Pfeiltasten wechseln | Die Auswahl ist aus Sitzentfernung eindeutig sichtbar. |
| USB-Medien mit OK öffnen | Der Dateimanager zeigt den Stick. Das Video lässt sich mit Ton abspielen. |
| Mit Zurück die Wiedergabe und den Browser verlassen | X3 Home zeigt die vorherige Auswahl. |
| Projektoreinstellungen öffnen | Die gewohnten Menüs für Fokus und Trapezkorrektur sind erreichbar. |
| Mit Zurück das Menü verlassen | Die Einstellungen bleiben ausgewählt. |
| Home drücken | Der bisherige Startbildschirm erscheint. |
| Projektor neu starten | X3 Home startet nicht von selbst. Die App bleibt im App-Menü erreichbar. |

Prüfe HDMI weiterhin mit der Quellentaste. Bei einem Fehler notiere die
gewählte Aktion, den angezeigten Text und ob die gleiche Funktion über
das bisherige Menü funktioniert. Die [APK-Analyse](android.md) belegt
die Einträge im Manifest.

Entferne bei Bedarf nur X3 Home über die Android-Appverwaltung.
Das lokale Buildskript signiert jeden Build neu. Deinstalliere deshalb
die vorige Version vor der Installation eines neuen Builds.
