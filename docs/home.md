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
X3 Home installiert und erreichbar. Das USB-Testvideo lief flüssig mit Ton.
Pause, Spulen und Rückkehr zu X3 Home funktionierten.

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

## X3 Launcher separat testen

Erstelle die APK mit `bash tools/build.sh launcher` und prüfe sie mit
`bash tools/home/check.sh launcher`. Installiere `build/launcher/X3-Launcher.apk`
neben X3 Home. Lass den Hersteller-Launcher aktiviert.

1. Öffne X3 Launcher im App-Menü. Drücke Zurück. Falls das Originalmenü
   nicht erscheint, beende den Test hier.
2. Öffne X3 Launcher erneut. Drücke ↓ und bestätige „Zur Home-Auswahl hinzufügen“.
3. Drücke Home. Falls Android fragt, wähle X3 Launcher nur einmal.
   Der Hersteller kann die Home-Taste fest belegt haben.
4. Öffne X3 Launcher bei Bedarf über das App-Menü. Mit ↓ und
   „Aus Home-Auswahl entfernen“ schaltest du die Registrierung wieder aus.
   Prüfe anschließend die Home-Taste. Der Test setzt keinen Standard.

Beim ersten Test öffnete die Home-Taste ohne Auswahl die Herstelleroberfläche.
X3 Homecheck zeigte X3 Launcher als Kandidaten an.

Baue mit `bash tools/build.sh homecheck` die separate Prüf-App
`build/homecheck/X3-Homecheck.apk`. Lass X3 Launcher installiert und
prüfe, ob die Schaltfläche „Aus Home-Auswahl entfernen“ zeigt. Lass
sie in diesem Zustand. Öffne X3 Homecheck und fotografiere die Anzeige.
Die App fragt das HOME-Ziel und die verfügbaren Kandidaten ab. Sie kann
nicht erkennen, ob die Fernbedienung diesen Android-Aufruf verwendet.

## Ergebnis von X3 Homecheck

Android wählte `com.hisilicon.bootwizard/.DefaultActivity` für HOME.
Weitere Kandidaten waren `com.launcher/.MainActivity`,
`de.lokal.x3launcher/.Home` und `com.android.tv.settings/.system.FallbackHome`.
Der Bootwizard deklariert HOME mit Priorität 1. Seine Methode
`goHome()` liest `ro.sys.force.launcher` und startet eine Komponente direkt.
Am X3 zeigte die Mess-App dafür `com.launcher/.MainActivity` an.

Für den Gerätestart liest `goBootApp()` separat `persist.sys.boot.application`.
In der gesicherten Hersteller-App öffnet `Sys_Parameter.onClick` die
`com.smart.setting.ejian.BootStartActivity`. Die Auswahl gilt für den Gerätestart.

## X3 Startmenü und Autostart am Gerät

Im normalen Einstellungsmenü fehlte die Start-App. Die separate App
`build/bootmenu/X3-Startmenue.apk` (Build mit `bash tools/build.sh bootmenu`)
öffnete über „Start-App auswählen …“ die Herstellerliste „Start Up“.
Ursprünglich war „Default Launcher“ markiert. Dort lässt sich die Auswahl
wieder ändern. Ein Neustart nach dem Zurückstellen wurde noch nicht getestet.

Nach Auswahl von „X3 Launcher“ erschien beim Einschalten zunächst das
XuanPad-Startbild, dann eine helle Fläche mit acht farbigen Balken und „loading“ und direkt X3 Launcher.
Das Herstellermenü war bis zum Druck auf die Home-Taste nicht zu sehen.
Dauer und Ursache der Ladephase sind ungeklärt.

In `DefaultActivity.onCreate()` unterscheidet der Bootwizard den ersten
Aufruf über `sys.boot.first.enter_system` von späteren Aufrufen. Im Zweig
für eine konfigurierte Start-App ruft er später nur dann `goBootApp()`
auf, wenn `ro.sys.bootapp.support_home` aktiv ist (Vorgabe false).
Sonst folgt `goHome()`. Der Wert von `ro.sys.bootapp.support_home` blieb
unbekannt. Der Weg des Tastendrucks ist ungeprüft.

## Startzeit messen

Mit `bash tools/build.sh timing` entsteht `build/timing/X3-Startzeit.apk`.
Die Messversion verwendet die beiden Kacheln von X3 Home und hat keinen
HOME-Eintrag. Installiere sie zusätzlich und wähle in X3 Startmenü
„X3 Startzeit“. Starte den Projektor vollständig neu. Fotografiere die
vier Zeilen vor dem ersten Tastendruck. Wähle anschließend im Startmenü
wieder „X3 Launcher“, bevor du die Messversion entfernst.

Die erste Zahl zeigt die Systemlaufzeit beim Prozessstart. Die nächsten
beiden messen die Zeit bis zum Eintritt in onCreate und von dort bis zum
ersten onDraw. Nur ein Kaltstart mit neuem Prozess ist aussagekräftig.
Der Beginn der Projektion und die Dauer der Balkenanimation lassen sich
daraus allein nicht ableiten. Dafür beim selben Start die Zeit vom
Einschalten bis zum Logo, zu den Balken und zu den Kacheln notieren.

Nach dem ersten Zeichnen fragt die App über getprop ausschließlich
`ro.sys.bootapp.support_home` und `ro.sys.force.launcher` ab. „Unbekannt“
kann einen fehlenden oder unlesbaren Wert bedeuten. Die Abfrage ändert
keine Einstellungen und erfasst keinen Tastendruck.

## Erste Messung mit X3 Startzeit (IMG_1480)

Manuell gemessen waren es rund 40 Sekunden. Beim Start des App-Prozesses
zeigte die Systemuhr bereits 36,67 Sekunden Laufzeit. Bis `onCreate`
vergingen weitere 243 ms und bis zum ersten `onDraw` noch 161 ms.
Damit begann das Zeichnen nach 404 ms im Prozess und rund 37,07 Sekunden
Systemlaufzeit. Die Messung betrifft die separate Mess-App. Die Differenz
zur Stoppuhr lässt sich keiner einzelnen Startphase zuordnen.

`ro.sys.force.launcher` zeigte auf `com.launcher/.MainActivity`.
Das passt zur Rückkehr ins Originalmenü bei Home. Die Anzeige „unbekannt“
für `ro.sys.bootapp.support_home` belegt keinen expliziten Wert `false`.

## X3 Plus auf dem Projektor testen

`bash tools/build.sh plus` erzeugt `build/plus/X3-Plus.apk`. Installiere
X3 Plus zusätzlich und öffne es im App-Menü. Der Autostart bleibt unverändert.
Mit ↓ erreichst du Quellen, Bild und Start, App-Verwaltung und den Home-Test.
Die Menüaufrufe stehen in den gesicherten APKs. Ob HDMI als Quelle erscheint
und die Bildmenüs ohne weitere Parameter funktionieren, ist am Gerät zu prüfen.

Wähle „Home testen“, öffne USB-Medien und drücke innerhalb von zwei Minuten
Home. X3 Plus wartet einmalig auf CLOSE_SYSTEM_DIALOGS mit dem Grund
`homekey`. Der Empfänger in UpgradeWindow der Hersteller-App com.smart.mware
kennt diesen Grund. Das belegt keine Zustellung an Drittanbieter.

Nach Empfang beendet X3 Plus den Test und versucht nach 450 ms, wieder
in den Vordergrund zu kommen. Die Verzögerung soll dem Originalmenü Zeit
zum Öffnen geben. Sie ist noch nicht am Gerät geprüft. Home bleibt bei der
Firmware. Falls das Originalmenü bleibt, öffne X3 Plus manuell und prüfe
die Meldung. Android kann den Prozess im Hintergrund beenden. Dann geht
auch das Ergebnis verloren. „Test stoppen“ beendet das Warten vorzeitig.
