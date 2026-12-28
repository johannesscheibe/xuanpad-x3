# X3 ohne Netz nutzen

Prüfe zuerst, ob der zusammengebaute X3 mit der installierten Firmware,
der Fernbedienung und einem USB-Stick allein auskommt. Du brauchst weder
Rechner noch Konto. HDMI ist optional. Am Gerät wurde für diesen Bericht
nichts getestet oder geändert.

## Prüfliste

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

| Funktion | Stand vor der Prüfung |
|---|---|
| Lokale Wiedergabe | Unbekannt. Ein USB-Export belegt keine Videowiedergabe. |
| HDMI-Eingang | Abgeleitet aus HDMIIn1Check und HDMIIn2Check in `com.smart.dmg`. |
| Fokus | Abgeleitet aus Autofokus-Hinweisen in `com.smart.ai.graphics`. |
| Trapezkorrektur | Abgeleitet aus ManualKeystoneActivity in `com.smart.setting`. |
| Kühlung | Unbekannt. Die Lüftersteuerung ist keinem Paket zugeordnet. |

Die [APK-Analyse](apks.md#package-references-and-test-order) begründet die
Testreihenfolge. Sie belegt weder die Wirkung der Schalter noch den
Offlinebetrieb. Die vorhandenen Treiber bleiben erhalten. Startablauf,
Systemupdates und Systemrechte bleiben unter Herstellerkontrolle.
Der Einfluss auf Hintergrunddienste und Funk hängt von den verfügbaren
Schaltern ab. Ein physischer Funkschalter ist nicht belegt.

Die Einschätzung ist vorläufig. Entscheidend ist C mit funktionierender
Bedienung, USB-Wiedergabe und unauffälliger Kühlung. Ein kurzer Lauf
kann die thermische Sicherheit im Dauerbetrieb nicht bestätigen.
