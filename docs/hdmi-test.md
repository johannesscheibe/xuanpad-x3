# HDMI mit X3 Plus 0.8.0

Der Gerätetest mit der Vorschau bestätigte den wiederholten Wechsel
zwischen USB und HDMI ohne Tastendruck zum Neuverbinden. X3 bindet die
Anzeige nach 800 ms erneut. OK löst diesen Schritt manuell aus.

## Messungen während der Entwicklung

Der Gerätetest bestätigte beide Anzeigevarianten. Bei A lieferten
`setVideoDisplay(Surface)` und `selectSource(10, 0)` jeweils 0. Der
Signalstatus wechselte von 1 auf 0 und blieb nach dem Schließen bei 0.
Bei B lieferte die Bindung an den SurfaceHolder 0 und die erneute
Quellenwahl −1. Beide Freigaben lieferten 0. B wurde nur nach A getestet.

In 0.8.0 öffnet OK auf HDMI Variante A, sofern Quelle 10
ausgewählt und verfügbar ist. Langes OK öffnet die Herstellerwahl.
Noch am Gerät zu prüfen sind Kaltstart mit HDMI, erneutes Öffnen,
Rückkehr mit Home und Ton beim anschließenden USB-Video.

## HDMI schließen und USB erneut starten

Im Gerätetest lief das USB-Video vor dem direkten HDMI-Aufruf. Danach
blieb das Bild schwarz. Nach HDMI über die Herstellerwahl lief USB wieder.

Die Logtexte von `SourceManagerImpl` in den exportierten Hersteller-APKs
nennen für `selectSource` die Parameter `srcId` und `mainWindow`, für
`deselectSource` dagegen `srcId` und `destroy`. Mit
`deselectSource(10, true)` vor `clearVideoDisplay` lief USB nach beiden
HDMI-Aufrufen. Beim zweiten HDMI-Aufruf blieb das Bild schwarz.
Mit `destroy=false` brachte OK das Bild zurück. Start, Signal,
Lösen und Binden zeigten jeweils 0. X3 bindet die Anzeige
einmal 800 ms nach dem HDMI-Start neu. Die Wartezeit ist ein Testwert.
Ein früherer Druck auf OK übernimmt diesen Schritt. Beim Schließen
entfällt der geplante Aufruf. Die genaue Aufrufsequenz der TV-App
ist unbekannt. X3 wählt HDMI nur ab, wenn die Auswahl 0 zurückgab
und die ausgewählte Quelle weiterhin 10 ist.

Nach einem Neustart USB abspielen, HDMI mit kurzem OK öffnen und mit
Zurück schließen. Beide Codes ablesen und dasselbe Video erneut starten.
Danach HDMI erneut öffnen und den Wechsel wiederholen. Bild und Ton
prüfen. Zwei Nullcodes allein bestätigen die Wiedergabe noch nicht.

## Vergleichsmessung

Stecke den USB-Stick ein und lasse ihn für alle Messungen am Projektor.
Öffne für jede Messung **Diagnose** neu. Wähle **Bericht auf USB speichern**
und warte auf die Bestätigung. X3 liest die Werte beim Öffnen der Diagnose.
Warte zwischen den Exporten jeweils mindestens fünf Sekunden.

1. Speichere den ersten Bericht ohne HDMI-Kabel.
2. Schließe eine eingeschaltete HDMI-Quelle mit laufendem Video an.
   Speichere den zweiten Bericht auf dem Startbildschirm vor der Quellenwahl.
3. Öffne **HDMI** und wähle den Eingang. Prüfe Bild und Ton. Drücke
   **Zurück** und speichere den dritten Bericht in X3 Plus.
4. Ziehe das HDMI-Kabel ab und speichere den vierten Bericht.

Falls der Projektor automatisch umschaltet, notiere die tatsächliche
Reihenfolge. Prüfe danach, ob ein USB-Video wieder mit Ton startet.

## Auswertung

Am Mac liest `python3 tools/compare_hdmi.py` die Berichte vom SANDISK
nach Änderungszeit. Bei älteren Berichten oder unklarer Reihenfolge die
vier Dateipfade ausdrücklich in Messreihenfolge übergeben.

Vergleiche zuerst Messung 1 und 4. Stimmen sie überein, prüfe, welche
Werte sich mit angeschlossener Quelle ändern. Messung 3 erfasst den
Zustand nach der Rückkehr. Die aktive Eingangs-ID während der Wiedergabe
bleibt damit offen. Für die direkte Umschaltung brauchen wir zusätzlich
eine bestätigte Zuordnung zum Anschluss und einen getesteten Rückweg.
