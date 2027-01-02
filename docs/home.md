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

## X3 Plus 0.2

In 0.1 funktionierten HDMI-Auswahl und einmalige Rückkehr nach 450 ms
am Gerät. Kurz war das Originalmenü sichtbar.

`bash tools/build.sh plus` erzeugt `build/plus/X3-Plus.apk`. Wegen der
wechselnden Signatur zuerst die alte Plus-Version deinstallieren.
X3 Startmenü als Rückweg behalten. X3 Plus manuell öffnen und nach
erfolgreichem Test unter „Bild & Start“ → „Start-App“ auswählen.

Ab dem Start lauscht 0.2 auf CLOSE_SYSTEM_DIALOGS mit dem Grund
`homekey`. Die App holt sich nach 100 ms in den Vordergrund. Über
die Home-Schaltfläche sind auch 450 ms und „Aus“ wählbar. Die Auswahl
bleibt gespeichert. „Aus“ beendet das Lauschen und verwirft ausstehende
Rückrufe. Die Firmware behält die Home-Taste. Beendet Android die Aktivität
oder den Prozess, muss X3 Plus erneut geöffnet werden.

Am Gerät mehrmals aus USB und Einstellungen Home drücken. Falls das
Originalmenü bleibt, 450 ms testen. Mit „Aus“ muss Home beim Original
bleiben. Nach einem Neustart die gespeicherte Auswahl prüfen.

Im Gerätetest mit 0.2 gelang die Rückkehr ohne sichtbares Originalmenü.
Beim ersten HDMI-Test blieb die Herstelleroberfläche sichtbar. Beim
erneuten Test trat das weder mit 450 ms noch mit 100 ms auf. Ursache
und verwendete Taste beim ersten Versuch sind offen. Die Quellenauswahl ruft über
`ProjectionUtil.selectSource()` und `startAtv()` die separate Aktivität
`com.hisilicon.tvui.MainActivity` auf. Ob X3 Plus beim Verlassen von HDMI
das Home-Signal erhält, ist offen.

## X3 Plus 0.4

Die Screenshots zeigen die gerenderte App mit 1280 × 720 Pixeln.
Mit den Pfeiltasten wechselst du zwischen den Kacheln. OK führt die
ausgewählte Aktion aus.

![USB ist ausgewählt. Oben steht die Erklärung zur Medienwiedergabe.](screenshots/x3-plus-0.4/usb.png)

Alle neun Funktionen stehen auf einem Bildschirm. USB und die Geräteoptionen
liegen links auf blauen Kacheln, HDMI und die Bildeinstellungen rechts auf
petrolfarbenen. Die ausgewählte Kachel wird hell und etwas größer. Oben stehen
ihr voller Name und eine kurze Erklärung. Fehler erscheinen dort auf gelbem Grund.

Die Wandfotos vom Test der ersten Apps haben die Gestaltung bestimmt. Dunkle
Flächen und dünne Linien waren auf der Wand kaum zu sehen. Text unten links
verblasste im Raumlicht. Deshalb nutzt 0.4 große Farbflächen und massive
Symbole. Die Erklärung steht oben.

OK auf „Home“ wechselt zwischen 100 ms, 450 ms und „Aus“. Die Auswahl bleibt
gespeichert. Nach einem Update durch Deinstallation gilt wieder die Vorgabe
100 ms. „Projektor“ öffnet die Projektoreinstellungen, „Original“ das
Herstellermenü. „Start-App“ ersetzt den früheren Weg über „Bild & Start“.

### Gerätetest mit Version 0.4

Der Besitzer hat Version 0.4 auf dem X3 getestet und bestätigt, dass
alle Funktionen wie erwartet arbeiten. Auf dem Foto ist „Bildmodus“
unten rechts ausgewählt. Die helle Kachel hebt sich auf der Wand klar
ab. „Home 100“ zeigt die eingestellte Rückkehrzeit von 100 ms.

<img src="screenshots/x3-plus-0.4/projector.jpg" width="520" alt="X3 Plus auf der Wand mit ausgewähltem Bildmodus">

### Home-Rückkehr in 0.4 ausschalten

Wähle die Kachel mit dem Haus und drücke OK, bis „Home aus“ erscheint.
Dann führt die Home-Taste zum Originalmenü. Ein weiterer Druck auf OK
aktiviert wieder die Rückkehr nach 100 ms.

![Die ausgewählte Home-Kachel zeigt „Home aus“.](screenshots/x3-plus-0.4/home-off.png)

### Wenn die Quellenauswahl fehlt

Dieser Screenshot zeigt einen simulierten Fehler. Fehlt das Menü,
verwende die Quellentaste der Fernbedienung. Im Gerätetest mit 0.1
ließ sich die HDMI-Auswahl öffnen.

![Gelber Hinweis über der HDMI-Kachel mit Verweis auf die Quellentaste.](screenshots/x3-plus-0.4/source-error.png)

## X3 Plus 0.7

Öffne in 0.6 **Update** mit der signierten `X3-Plus.apk` im Hauptordner
des Sticks. Bestätige das Update im Android-Installer. Die separate
Studio-Vorschau speichert ihre Profile in eigenen App-Daten.

- **USB** öffnet die Videoliste. Halte OK auf USB für den bisherigen Dateimanager.
- Im Video pausiert OK oder setzt die Wiedergabe fort. Links und rechts
  springen zehn Sekunden. Oben öffnet **Bild und Ton** mit laufendem Video.
- **Behalten** übernimmt die Vorschau. **Zurück** versucht, die Ausgangswerte
  wiederherzustellen. Bei einem Abbruch öffne **Bild und Ton** erneut und
  wähle **Zurücksetzen**. Drei Bildprofile speichern die Werte ohne Lautstärke.
- Halte OK auf **Bild und Ton** für das ursprüngliche Bildmenü.
- **Diagnose** enthält jetzt auch die Rohwerte für HDMI und Quellen.
  Die HDMI-Kachel öffnet weiterhin die Quellenauswahl des Herstellers.

Im [Gerätetest](x3-studio.md) war die Wirkung der Sättigung am Video sichtbar.
Die sichtbare Wirkung der übrigen Bildregler ist offen.

## Diagnose in X3 Plus 0.6

Die Kachel „Diagnose“ steht unter USB. Beim Öffnen
liest X3 Plus die Werte einmal aus. Für eine neue Messung das Menü schließen
und erneut öffnen. Zurück führt von einer Detailseite zur Auswahl.

- „USB und ADB“ zeigt die sichtbaren USB-Gerätecontroller, die konfigurierte
  und die aktive USB-Funktion sowie den Status von adbd und adb_enabled.
  Ein sichtbarer Controller belegt noch keine Verbindung zur äußeren Buchse.
- „Android-Einrichtung“ zeigt die Einrichtungswerte aus BeamerCheck USB 1.3.
- „Systeminformationen“ zeigt unter anderem Board, Hardware, Android-Build
  und Sicherheitspatch.
- „Bericht auf USB speichern“ schreibt alle drei Bereiche als UTF-8-Text
  nach `Android/data/de.lokal.plus/files/X3-Diagnose-*.txt`. Nur einen
  beschreibbaren Stick anschließen. Vor dem Abziehen die Meldung abwarten.

„Unbekannt“ bedeutet, dass die Abfrage keinen Wert geliefert hat.
„Nicht lesbar“ bedeutet, dass die Abfrage fehlgeschlagen ist.
Beide Fälle lassen den tatsächlichen Dienststatus offen.

Für die Home-Taste auf „Original“ OK halten. Dort stehen „100 ms“,
„450 ms“ und „Aus“ zur Wahl. „Aus“ lässt die Home-Taste beim
Originalmenü. Die Auswahl bleibt gespeichert.

## X3 Plus 0.8.0

- **HDMI** öffnet den Eingang direkt. Der [Wechsel von USB zu HDMI und zurück](hdmi-test.md) gelang im Gerätetest mehrfach. Langes OK öffnet die Quellenwahl.
- **Fokus** zeigt Linien in drei Breiten in der Mitte und am Rand. ↑ und ↓ verstellen die Schärfe direkt. Kurzes Drücken bewegt die Linse um einen Schritt. Halten bewegt sie bis zum Loslassen, höchstens 1,2 Sekunden pro Tastendruck. OK blendet die Hinweise ein oder aus. Die direkte Steuerung funktionierte am Testgerät.
- **Trapez** zeigt ein Raster. OK öffnet die Korrektur des Herstellers. Die doppelte App-Auswahl entfällt. X3 kann die Ecken noch nicht selbst einstellen.
- **USB** öffnet den eigenen Videoplayer. Langes OK auf einer Videodatei wählt den zweiten Player.

Die Gerätetests liefen mit der separat installierten Vorschau. Das Update der signierten App von 0.7.0 auf 0.8.0 steht noch aus.

## X3 Plus 0.9.0

Die Vorschau bestand den Gerätetest für die Trapezkorrektur. Beide Schreibtests
bestätigten den geänderten Wert und die Rückkehr zum Ausgangswert. Der Besitzer
bestätigte anschließend die Korrektur, den Wechsel zu HDMI und die Wiederherstellung.
Die Speicherung über einen Neustart ist noch offen.

Im Raster verschieben die Pfeiltasten die gewählte Ecke. OK öffnet die Auswahl
für Ecke, Spiegelung, Speichern und Wiederherstellen. Zurück verwirft den Entwurf.
X3 sichert vor dem Speichern die bisherigen Werte in den App-Daten.
Eine Deinstallation löscht diese Sicherung. Bei unterbrochener Änderung zuerst
in derselben App die Sicherung wiederherstellen.

X3 schreibt beide Gruppen von Eckwerten. Die Klasse für den HiSilicon-Dienst
lädt X3 aus der vorinstallierten App `com.smart.setting`. Diese App muss
installiert bleiben. Die Zugriffsrechte stammen weiterhin von X3.

## X3 Plus 1.0 RC 1

Auf der Startseite liegen die beiden Quellen oben. Darunter stehen vier
Werkzeuge. Die Fußzeile zeigt, was ein kurzer oder langer Druck auf OK
auslöst. Die Bilder zeigen die Android-9-Simulation mit 1280 × 720 Pixeln.
Der [Test am Projektor](offline.md#abnahme-für-x3-plus-10) steht noch aus.

![Startseite von X3 Plus mit ausgewählter USB-Kachel](screenshots/x3-plus-1.0-rc.1/plus-home.png)

| Kachel | OK drücken | OK halten |
|---|---|---|
| USB | Videos durchsuchen | Dateimanager für Dateien und APKs |
| HDMI | HDMI anzeigen | Quellenwahl |
| Fokus | Mit ↑ und ↓ die Linse bewegen | Projektoreinstellungen |
| Trapez | Ecken im Raster einstellen | Trapezmenü des Herstellers |
| Bild + Ton | Regler mit Testbild öffnen | Bildmodus des Herstellers |
| Extras | Zweite Seite öffnen | – |

**USB.** Auf einer Videodatei startet OK den ersten Player, langes OK
den zweiten. OK pausiert und setzt fort. ← und → springen zehn Sekunden,
wenn die Länge bekannt ist. ↑ öffnet die Regler. Auf **Lautstärke**
schaltet OK den Ton aus oder wieder ein. **Behalten** übernimmt die
Änderungen. Zurück verwirft offene Änderungen. Die drei Bildprofile
speichern die Bildwerte ohne Lautstärke.

**HDMI.** ↑ öffnet die Regler im laufenden Bild. ↑ und ↓ wechseln den
Regler, ← und → ändern den Wert. OK übernimmt alle Änderungen, Zurück
verwirft sie. Bei geschlossenen Reglern verbindet OK das Bild erneut
und Zurück beendet HDMI. Erscheint **Offene HDMI-Vorschau** beim nächsten
Öffnen, mit Zurück die vorherigen Werte wiederherstellen oder mit OK die
aktuellen behalten.

**Trapez.** Die Pfeile bewegen die gewählte Ecke im Entwurf. Erst
**OK → Am Projektor speichern → Anwenden** ändert die Projektion für alle
Quellen. Bei einer Unterbrechung in derselben App **OK → Sicherung
wiederherstellen** wählen. Vorher weder die App entfernen noch ihre Daten
löschen.

![Extras von X3 Plus mit Update, Diagnose, Start-App, Home-Taste, Apps und Original](screenshots/x3-plus-1.0-rc.1/plus-extras.png)

**Extras.** Die blaue App **X3 Plus** bietet hier **Update**. Die gelbe
**X3 Vorschau** hat an derselben Stelle **Beenden**. **Start-App** legt
fest, was nach dem Einschalten erscheint. **Home-Taste** steuert die
Rückkehr zur laufenden App. In der Vorschau ist diese Rückkehr anfangs
ausgeschaltet. **Original** öffnet das Herstellermenü. Zurück führt von
Extras wieder zur Startseite.
