# X3 ohne Netz nutzen

## Abnahme für X3 Plus 1.0

Frühere Versionen haben USB, HDMI, Fokus und Trapez am Gerät einzeln
bestanden. Der gemeinsame Test mit **X3 Vorschau 1.0.0-rc.1** steht aus.
Ziel ist die tägliche Bedienung mit der Fernbedienung ohne Netz, Konto
oder angeschlossenen Computer.

### Einmal vorbereiten

1. Einen beschreibbaren Stick mit `X3-Vorschau.apk` und einem bekannten
   Video mit Ton für mindestens eine Stunde vorbereiten. Keine Firmware
   auf den Stick legen. Eine HDMI-Quelle mit Bild und Ton bereithalten.
2. Bisherige Start-App und Home-Einstellung notieren. Die Home-Rückkehr
   in X3 Plus ausschalten. In älteren Versionen dazu auf **Original** OK
   halten. X3 Plus und alle Herstellerpakete installiert lassen.
3. Falls eine ältere Vorschau installiert ist, dort zuerst offene Änderungen
   zurücksetzen und benötigte Trapezsicherungen wiederherstellen. Ist sie
   die Start-App, vor dem Entfernen **Default Launcher** wählen.
   Die Testsignatur kann wechseln. Nur bei einem Signaturkonflikt die alte
   **X3 Vorschau** entfernen. Dabei gehen ihre Profile und Sicherungen verloren.
4. Im Dateimanager des Projektors `X3-Vorschau.apk` öffnen und installieren.
   Die gelbe **X3 Vorschau** öffnen. Unter **Extras → Start-App** diese
   Vorschau auswählen und unter **Home-Taste** 100 ms einstellen. Die
   Home-Rückkehr darf nur in einer App aktiv sein.

![Extras der Vorschau mit Beenden und anfangs ausgeschalteter Home-Rückkehr, unter Android 9 gerendert](screenshots/x3-plus-1.0-rc.1/preview-extras.png)

### Ein Durchgang am Projektor

Bei einer Temperaturwarnung oder einem Lüfterausfall den Test abbrechen
und das Gerät regulär ausschalten. Vor dem Trennen vom Strom immer den
Lüfternachlauf abwarten.

- [ ] **Kaltstart.** WLAN ausschalten, LAN trennen. Bluetooth für die
  Fernbedienung bei Bedarf eingeschaltet lassen. Regulär ausschalten und
  einen Kaltstart ohne Stick machen. Nach Logo und Ladeanimation soll die
  Vorschau ohne Anmeldung erscheinen. WLAN muss aus bleiben.
- [ ] **USB.** Stick einstecken, Lesezugriff erlauben. Bild, Ton, Pause und
  Springen prüfen. Zur Dateiliste zurückkehren. Ohne laufende Wiedergabe
  den Stick abziehen und **Neu einlesen** wählen. Nach dem Einstecken
  erneut einlesen und dasselbe Video starten.
- [ ] **Bild und Ton.** Im Video ↑ drücken. Ausgangswerte notieren.
  Bei hörbarem Ton auf **Lautstärke** OK drücken, **Behalten** wählen und
  das Menü schließen. Erneut öffnen und mit OK den vorigen Pegel
  wiederherstellen. **Behalten** wählen. Sättigung ändern, ein freies
  Bildprofil speichern und mit Zurück verwerfen. Lautstärke ändern und
  das Profil laden. Nur die Bildwerte sollen wechseln. **Zurücksetzen**
  wählen. Eine kleine Änderung der Sättigung für den Neustart behalten.
  Gelesene Werte und sichtbare Wirkung im Video getrennt notieren.
- [ ] **Quellen.** USB → HDMI → USB → HDMI → USB mit Bild und Ton prüfen.
  Das HDMI-Kabel während der HDMI-Anzeige abziehen und wieder einstecken.
  Falls das Bild schwarz bleibt, bei geschlossenen Reglern OK drücken.
  Notieren, ob das Bild von selbst oder erst nach OK zurückkehrt.
- [ ] **HDMI-Regler.** Mit ↑ öffnen. Mit ↑ und ↓ auswählen, mit ← und →
  ändern. Zurück muss die Änderung verwerfen. OK muss sie übernehmen.
  Bei einer weiteren Änderung Home drücken. HDMI erneut öffnen. Die
  Änderung muss verworfen sein oder sich im Hinweis **Offene HDMI-Vorschau**
  mit Zurück verwerfen lassen. Ausgangswerte prüfen.
- [ ] **Optik.** Im Fokusbild ↑ und ↓ kurz drücken und halten. Beim
  Loslassen muss der Motor stoppen. Unter **Trapez** eine Ecke um wenige
  Pixel bewegen. Mit OK → **Am Projektor speichern** → **Anwenden**
  bestätigen. Bildkante bei HDMI prüfen. Bis zur Wiederherstellung keine
  zweite Änderung speichern, sonst ersetzt sie die Sicherung.
- [ ] **Dauerlauf.** Ein Video mindestens 60 Minuten offline abspielen.
  Auf Tonversatz, Aussetzer, unerwartete Dialoge und Lüfter achten. Mit
  Home zur Vorschau zurückkehren.
- [ ] **Neustart und Rückweg.** Zweiten Kaltstart ohne Stick durchführen.
  Start-App, Home, WLAN, Trapez und die gespeicherte Sättigung prüfen.
  Unter **Trapez** mit OK → **Sicherung wiederherstellen** → **Anwenden**
  die ursprünglichen Ecken wiederherstellen. Bild und Ton auf die
  notierten Werte setzen. Bei einer offenen Änderung die App installiert
  lassen, bis die Wiederherstellung bestätigt ist.
- [ ] **Bericht.** Stick einstecken. Unter **Extras → Diagnose → Bericht
  auf USB speichern** die Pfadmeldung abwarten. Die Datei liegt unter
  `Android/data/de.lokal.x3preview/files/X3-Diagnose-*.txt`. Den Stick vor
  der Deinstallation entnehmen und den Bericht sichern. Manuelle
  Beobachtungen zu Bild, Ton und Lüfter separat festhalten.

Zum Abschluss in der Vorschau die Home-Rückkehr ausschalten, die bisherige
Start-App wählen und **Extras → Beenden** drücken. Die vorherige
Home-Einstellung in X3 Plus wiederherstellen. Falls die Vorschau nicht
startet, über das Originalmenü **X3 Startmenü** öffnen und die Start-App
zurückstellen. Die [Testversion](releases.md#release-candidate-lokal-prüfen)
installiert keine Updates. Das signierte Update mit Erhalt der Einstellungen
braucht einen eigenen Test mit X3 Plus.

## Abhängigkeiten auf der getesteten Firmware

| Komponente | Aufgabe und Entscheidung |
|---|---|
| `com.smart.setting` | Installiert lassen. X3 lädt die HiSilicon-Klasse für die Trapezkorrektur aus der vorinstallierten APK. Sie stellt auch die Start-App-Auswahl bereit. |
| `com.smart.mware` | Aktiv lassen. Enthält Temperaturwarnung, Abschaltanforderung und Quellenwahl. Eine unabhängige Abschaltung ist nicht belegt. |
| `com.hisilicon.bootwizard`, `com.launcher` | Aktiv lassen. Der Bootwizard verarbeitet HOME. Der ursprüngliche Launcher bleibt der Rückweg. |
| HiSilicon TV-API, TV- und Systemdienste | HDMI, Bildregler und Fokus nutzen die TV-API. Die vollständige Dienstkette ist unbekannt. Keine Dienste abschalten. |
| `com.hisilicon.explorer`, Android-Paketinstallation | Für Dateien und manuelle Updates behalten. X3 spielt USB-Videos selbst ab. |
| `com.smart.adevice`, `com.smart.remote.control` | Keine direkte Abhängigkeit der Wiedergabe im X3-Code gefunden. Auswirkungen einer Deaktivierung auf System und Fernbedienung sind ungeprüft. |

Die Tabelle beruht auf dem X3-Code, den [APK-Befunden](apks.md) und den
[Gerätetests](home.md). Sie ist keine Freigabe für das Hauptnetz.
Die Herstellerdienste behalten ihre eigenen Berechtigungen.

## Separate Prüfliste für die Hersteller-Apps

Diese Versuche gehören nicht zur Abnahme der Vorschau.

Bei auffälliger Kühlung, etwa wenn der Lüfter im Betrieb aussetzt oder
eine Temperaturwarnung erscheint, sofort regulär ausschalten. Brich die
Prüfung ab. Warte vor jeder Netztrennung, bis der Lüfter stillsteht und
das Gerät vollständig heruntergefahren ist.

1. Lass die Internetsperre am Router aktiv. Notiere lokal den Zustand von
   LAN, WLAN, Bluetooth und Bildkorrektur. Verwende einen Stick nur mit
   einem bekannten Video. Stecke ihn erst nach dem Start ein.
2. **A · Ausgangszustand.** Starte nach kurzer Stromtrennung ohne Stick.
   Prüfe die Tabellenzeilen der Reihe nach. Stelle Fokus und Trapezkorrektur
   nach der Probe zurück. Wirf den Stick vor dem Ausschalten aus.
3. **B · Offline.** Schalte wieder ein. Ziehe ein vorhandenes LAN-Kabel ab.
   Vergiss gespeicherte WLANs und schalte WLAN aus. Zum erneuten Verbinden
   musst du den Zugang neu einrichten. Prüfe, ob die Fernbedienung als
   Bluetooth-Gerät verbunden ist. Lass Bluetooth bei Bedarf oder Zweifel
   an. Schalte es nur aus, wenn du es auch ohne Fernbedienung wieder
   einschalten kannst. Starte neu und prüfe alle Zeilen.
4. **C · Kaltstart offline.** Trenne nach dem Ausschalten kurz den Strom.
   Wiederhole A mit den Einstellungen aus B. Prüfe besonders, ob WLAN
   aus bleibt und du ohne Anmeldung direkt zum Video kommst.

| Prüfung | A | B | C |
|---|---|---|---|
| Start ohne Konto oder erzwungene Einrichtung | ? | ? | ? |
| LAN, WLAN und Bluetooth laut Menü | ? | ? | ? |
| Fernbedienung öffnet Einstellungen und führt zurück | ? | ? | ? |
| USB-Video startet mit Bild und Ton, Pause und Fortsetzen funktionieren | ? | ? | ? |
| Fokus macht Menütext sichtbar schärfer | ? | ? | ? |
| Trapezkorrektur verändert die Bildkanten | ? | ? | ? |
| Optional mit vorhandener HDMI-Quelle Bild und Ton prüfen, dann zurück zu USB | ? | ? | ? |
| Lüfter während der Wiedergabe, Warnungen und Nachlauf | ? | ? | ? |
| Reguläres Ausschalten gelingt | ? | ? | ? |
| Werbung, Aufforderungen und neue Fehler | ? | ? | ? |

Trage je Feld „ja“, „nein“ oder eine kurze Beobachtung ein. „?“ bedeutet
unbekannt, auch bei ausgelassenen Prüfungen. Bei einem neuen Fehler
brich ab und stelle die vorherigen Einstellungen einzeln wieder her.
Verbinde das Gerät nur bei Bedarf wieder mit dem gesperrten Netz.

## Optional bei störender Werbung oder Aufforderungen

Wenn B und C genügen, lass die Apps unverändert. Sonst prüfe zuerst,
ob das App-Menü Deaktivieren und erneutes Aktivieren unterstützt.
Fehlt ein sicherer Rückweg, hör auf.

1. Deaktiviere nur `com.smart.adevice`. Wiederhole C in einer Kopie der
   Tabelle und aktiviere die App wieder. Bei einem Fehler endet der Test.
2. Prüfe `com.smart.remote.control` genauso, aber nur, wenn du das
   App-Menü mit einer zweiten Eingabemethode bedienen kannst.
   Lass alle anderen Pakete aktiv.

## Belege und Bewertung

Die [Gerätenotizen](x3.md) belegen Android 9 und DNS-Anfragen im
Gastnetz trotz Internetsperre. Ohne Netzverbindung bleiben Sendeversuche
und mögliche Telemetrie ungeklärt. Das [USB-Paket](firmware.md) könnte
beim Einschalten ein Update starten. Seine Eignung für diese Platine
ist ungeklärt. Es gehört auf keinen Teststick.

Die [APK-Analyse](apks.md#package-references-and-test-order) begründet die
Testreihenfolge. Sie belegt weder die Wirkung der Schalter noch den
Offlinebetrieb. Die vorhandenen Treiber bleiben erhalten. Startablauf,
Systemupdates und Systemrechte bleiben unter Herstellerkontrolle.
Der Einfluss auf Hintergrunddienste und Funk hängt von den verfügbaren
Schaltern ab. Ein physischer Funkschalter ist nicht belegt.

Die Einschätzung ist vorläufig. Entscheidend ist C mit funktionierender
Bedienung, USB-Wiedergabe und unauffälliger Kühlung. Ein kurzer Lauf
kann die thermische Sicherheit im Dauerbetrieb nicht bestätigen.
