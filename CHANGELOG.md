<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="CHANGELOG.en.md">English</a>

<img src="docs/icon.png" width="72" alt="Gimbo Air">

# Änderungen

**Alle Neuerungen in Gimbo Air, die neueste Version zuerst.**

[README](README.md)

</div>

## 1.3.3

- Einstellungen am PC in zwei Spalten: alles auf einen Blick, ohne Blättern

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-4.svg" alt="4 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Entkoppeln vergisst nur noch den PC: Kamera-Upload, Papierkorb, Verlauf und die einmalige Einrichtung bleiben wie eingestellt |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Es öffnet sich höchstens ein Koppel-Fenster zur Zeit, auch wenn ein Gerät im WLAN viele Anfragen schickt |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Eine lange Übertragung neben vielen kleinen bleibt im Fortschritt sichtbar, und ein Update wartet, bis sie fertig ist |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Lässt sich eine Datei am PC nicht löschen (gerade offen), steht sie nicht mehr als gelöscht im Verlauf |

</details>

## 1.3.2

- Papierkorb am PC einstellbar: wie lange Gelöschtes in `.gimbo-papierkorb` bleibt (sofort bis 1 Jahr), Anzeige von Anzahl und Größe, Öffnen und Leeren; aufgeräumt wird jetzt auch beim Start und stündlich

## 1.3.1

- Ruhigere Knöpfe: Knöpfe, Schalter, Häkchen und Auswahl am Handy und am PC einfarbig gedämpft statt im bunten Verlauf, wie bei Gimbo Auth

## 1.3.0

- Deutlich schneller bei großen Ordnern: Das Handy liest 20.000 Dateien in 0,07 statt 9 Sekunden, Vorschaubilder und Anzeige bleiben auch bei tausenden Fotos flüssig
- Papierkorb am Handy: Aufbewahrung selbst wählbar, von sofort bis zu einem Jahr
- „Jetzt abgleichen“ dreht sich, bis der Abgleich fertig ist, und sagt dann, was herauskam
- Fingerzoom überall auf der Dateien-Fläche, auch neben und unter den Dateien

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-15.svg" alt="15 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Ändert sich eine Datei am Handy, während eine ältere Fassung vom PC kommt, wird sie nicht mehr überschrieben |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Eine Datei, die am PC gerade noch wächst (etwa eine Aufnahme), wird erst geholt, wenn sie fertig ist, statt immer wieder ganz |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Die Zeitumstellung auf USB-Sticks und Speicherkarten (FAT) lässt nicht mehr alle Dateien als geändert gelten |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Wird dieselbe Datei ein zweites Mal auf beiden Seiten geändert, bleibt der Abgleich nicht mehr hängen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Ist eine Datei am PC gerade offen (etwa in Excel), läuft kein Abgleich mehr im Sekundentakt, und bei einem Konflikt entstehen nicht immer neue Kopien in beiden Papierkörben |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Verschwindet eine Datei mitten im Abgleich, bricht die Verbindung nicht mehr ab |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Versteckte Dateien am PC werden mit abgeglichen |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Ist der PC angehalten, fragt das Handy nicht mehr im Sekundentakt nach, das schont den Akku |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Dateien in einem gerade neu entstandenen Ordner lösen wieder sofort einen Abgleich aus |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Beim Wechsel zwischen zwei großen Ordnern blitzt nicht mehr kurz der alte Inhalt auf |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Gelöschte Dateien mit gleichem Namen überschreiben sich im Papierkorb nicht mehr |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Wird die App mitten im Abgleich beendet, ist danach weniger nachzuholen |
| <picture><img src="https://img.shields.io/badge/Kamera--Upload-F59E0B?style=flat-square" alt="Kamera-Upload"></picture> | Ein anderes Foto mit schon vergebenem Namen ersetzt am PC nicht mehr das alte, beide bleiben; ein am Handy bearbeitetes Foto ersetzt genau seine alte Fassung |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Dateien, die zu groß für den Windows-Papierkorb sind, werden nicht mehr endgültig gelöscht, sondern landen in `.gimbo-papierkorb` |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Verschwindet das Handy ohne Abmelden aus dem WLAN, gibt der PC die Verbindung nach etwa zwei Minuten frei |

</details>

## 1.2.4

- Einmalige Einrichtung am Handy: Dateizugriff, Benachrichtigungen, Akku, Updates und bei Xiaomi der Autostart an einer Stelle, jede Erlaubnis nur einmal; später unter Einstellungen › Berechtigungen
- Updates der Handy-App ab Android 12 ohne erneutes Bestätigen

## 1.2.3

- Das Handy verbindet sich nach dem Tiefschlaf wieder von selbst mit dem PC

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Nach dem Tiefschlaf verbindet sich das Handy wieder von selbst, sobald das Netz frei ist oder der Bildschirm angeht, statt erst nach Minuten oder gar nicht |

</details>

## 1.2.2

- Neues Icon ohne das kleine G, passend zur Gimbo-Familie auf der Website; Windows zeigt es nach dem Update sofort

## 1.2.1

- Am Handy zeigt eine schlanke Zeile unter dem Titel die Verbindung zum PC, die Dateien bekommen mehr Platz

## 1.2.0

- Updates sind mit dem Gimbo-Schlüssel signiert: PC-Programm und Handy-App installieren nur Updates mit gültiger Signatur

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Das Update in der App prüfte die geladene Datei nur auf ihre Größe, jetzt auf ihre Prüfsumme |

</details>

## 1.1.2

- Klick aufs Symbol am PC klappt auch nach Tagen im Hintergrund, am Handy steht der Fortschritt nur noch einmal in der App

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-2.svg" alt="2 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Lief Gimbo Air einige Tage ohne Fenster, konnte ein Klick aufs Symbol mit einer Fehlermeldung scheitern, bis zum Neustart des Programms |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei offener App stand der Fortschritt doppelt: oben in der Karte und zusätzlich in einer schwebenden Karte unten |

</details>

## 1.1.1

- Gimbo Air bleibt auch bei großen Ordnern flüssig und räumt am PC abgebrochene Übertragungen nach einer Woche selbst weg

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-6.svg" alt="6 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Nach dem Einschalten des Kamera-Uploads oder einem neuen Air-Ordner kamen neue Dateien bei „Immer verbunden“ erst nach bis zu 15 Minuten statt sofort |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Abgebrochene Übertragungen großer Dateien blieben am PC unsichtbar liegen und belegten Platz |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei Ordnern mit Tausenden Dateien stockte die App nach jedem Abgleich kurz |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Lag eine Datei sehr tief in Unterordnern, ließ sie sich am Handy nicht löschen, und neue Fassungen vom PC kamen nie an |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei sehr vielen Unterordnern stockte das Öffnen der App kurz |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Dateien mit sehr langem Namen kamen nie am PC an |

</details>

## 1.1.0

- Meldung am PC: Kommen Dateien vom Handy an, zeigt Windows kurz unten rechts, was da ist; ein Klick zeigt die Datei im Explorer. Ein ganzer Schwung Fotos wird eine Meldung, abschaltbar in den Einstellungen
- Symbol mit Zustand: Ein farbiger Punkt am Symbol im Infobereich zeigt auf einen Blick verbunden (grün), überträgt (blau) oder angehalten (orange)
- Sortieren am Handy nach Name, Datum oder Größe, das Neueste oder Größte oben; die App merkt sich die Wahl
- Listenansicht: Ganz groß gezoomt (− / + oder zwei Finger) zeigt der Explorer eine Liste mit Name, Größe und Datum
- Videos erkennbar: ▶ mit der Länge auf jeder Video-Kachel
- Schnellschalter: Gimbo Air als Kachel in den Schnelleinstellungen, ein Tippen gleicht ab, darunter steht der Zustand
- Einstellungen am Handy übersichtlicher gegliedert, der Kamera-Upload zeigt, wie viele Dateien schon am PC sind

## 1.0.0

- Kamera-Upload: Fotos und Videos vom Handy (z. B. DCIM/Camera) gehen von selbst zum PC, in einen eigenen Ordner (Bilder › Gimbo Air Kamera). Nur in diese Richtung, nichts kommt zurück aufs Handy, und am Handy Gelöschtes bleibt am PC. An- und abschalten in den Einstellungen
- Speicher voll: Hat das Handy keinen Platz mehr, kommt vom PC, was noch passt; der Rest wartet, und oben steht „Speicher voll · n vom PC warten“ statt eines abgebrochenen Abgleichs
- Suche: Die Lupe oben durchsucht den Ordner samt Unterordnern nach Namen, auch zusammen mit den Filtern
- Konflikte sichtbar: Ändert sich eine Datei auf beiden Seiten, steht das jetzt im Verlauf (beide Fassungen bleiben, die vom PC mit „(PC)“)
- Teilen blockiert nicht mehr: Während Gimbo Air ein großes Video übernimmt, bleibt die andere App bedienbar

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Wechselte man während des Übernehmens in eine andere App, brach das Teilen ab und die Datei fehlte |

</details>

## 0.4.8

- Neues Handy-Icon ohne Rand: der Air-Verlauf füllt das ganze Icon, darauf nur die Pfeile. Rund, eckig und im Teilen-Menü sieht es jetzt stimmig aus
- Dateien größer oder kleiner zeigen: mit − und + neben dem Ordnerpfad oder mit zwei Fingern, von 2 bis 6 Spalten. Die App merkt sich die Größe
- „Was ist neu“ zeigt nur noch die aktuelle Version, alle früheren stehen aufklappbar darunter

## 0.4.7

- Die Handy-App lässt sich wieder über die vorige Version installieren: 0.4.6 trug intern noch die Versionsnummer von 0.4.5, darum lehnte Android sie ab. Die Nummer ergibt sich jetzt aus der Version und kann nicht mehr vergessen werden

## 0.4.6

- Teilen › Gimbo Air nimmt jetzt auch Links und Text an: sie landen als .txt-Datei im Air-Ordner

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-4.svg" alt="4 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Dateien aus WhatsApp, Galerie, Browser und anderen Apps kommen wieder an. Gimbo Air schloss sich zu früh, bevor es sie lesen durfte |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Apps, die geteilte Dateien nur auf dem neueren Weg mitgeben, werden erkannt |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Geteilte Dateien ohne Namen oder Endung bekommen die passende Endung, statt als „Datei“ anzukommen |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Klappt eine Datei nicht, sagt Gimbo Air es, statt still nichts zu tun |

</details>

## 0.4.5

- Verlauf abschaltbar: Schalter „Verlauf führen“ am Handy und am PC, aus löscht die Liste der Übertragungen gleich mit
- Am PC stehen alle Versionen jetzt in einem eigenen, scrollbaren Fenster („Alle Versionen anzeigen …“), die Einstellungen zeigen nur noch die neueste

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-6.svg" alt="6 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Eine Datei, die sich nicht ablegen lässt (z. B. am PC gerade in Excel offen oder mit sehr langem Namen), wird nur übersprungen und später neu versucht; bisher stoppte sie den ganzen Abgleich |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Zwei Handys mit gleichem Namen (z. B. gleiches Modell) bleiben beide gekoppelt, statt sich gegenseitig abzumelden |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Auf USB-Sticks und Netzlaufwerken landet Gelöschtes jetzt in .gimbo-papierkorb (30 Tage), statt dass Windows es ohne Papierkorb endgültig löscht |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Löschen oder Verschieben in der App hebelt die Rückfrage nicht mehr aus, wenn gleichzeitig am PC sehr viele Dateien fehlen |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | „Immer verbunden“: Neue Dateien, die während eines Abgleichs entstehen (z. B. ein Foto während eines langen Downloads), gehen gleich danach zum PC statt erst nach bis zu 15 Minuten |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Liegt der Air-Ordner am PC auf einem USB-Stick (exFAT/FAT32), kommt eine Datei vom Handy nicht mehr ein zweites Mal zurück |

</details>

## 0.4.4

- Updates direkt am Tray-Symbol: Rechtsklick › Nach Updates suchen (mit kurzer Windows-Meldung) oder Update installieren; ein gefundenes Update steht auch im Fenster am Symbol und im Tooltip

## 0.4.3

- Info-Karte ganz unten in den Einstellungen von Handy und PC, wie in der Gimbo-Familie: Version, kurze Beschreibung und ein Knopf zur Projektseite auf GitHub

## 0.4.2

- Alle Änderungen sind in der App eingebaut: Handy (Einstellungen) und PC (Programm-Update) zeigen unter „Was ist neu“ jede Version zum Aufklappen (die neuesten fünf, ältere auf Knopfdruck), auch offline und nach dem Update

## 0.4.1

- „Immer verbunden“ schont den Akku: Ohne WLAN sucht das Handy gar nicht erst nach dem PC, ist der PC aus, fragt es immer seltener, und im Heim-WLAN wacht es nur noch etwa alle 4 Minuten statt alle 20 Sekunden auf, Änderungen kommen trotzdem sofort an

## 0.4.0

- Dateien und Ordner am Handy auswählen (lang drücken, einzeln oder alle) und teilen, kopieren, verschieben, umbenennen oder löschen; neue Ordner anlegen
- Ganze Ordner auf einmal hinzufügen: am Handy über „+“ mit allen Unterordnern, am PC per Rechtsklick › Senden an › Gimbo Air
- „Immer verbunden“: Das Handy gleicht auch bei geschlossener App sofort ab und startet nach einem Neustart von selbst; auf Xiaomi, Redmi und Poco führt die App zu den nötigen Einstellungen für Autostart und Akku
- Updates wie in der Gimbo-Familie: Die Handy-App meldet neue Versionen und installiert sie mit einem Tipp, das PC-Programm spielt sie auf Wunsch selbst ein

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei geschlossener App kam auf manchen Handys (z. B. Xiaomi mit HyperOS) nichts an, weil das System den Abgleich im Hintergrund schlafen legte |

</details>

## 0.3.0

- Bis zu 8 Dateien gleichzeitig: Viele kleine Dateien wie Fotos sind im WLAN um ein Vielfaches schneller abgeglichen (gemessen 5- bis 10-mal)
- Weniger Wartezeit je Datei: Kleine Dateien gehen ohne vorherige Rückfrage zum PC, und halbe Übertragungen liegen am Handy direkt neben dem Ziel
- Änderungen am PC kommen bei offener App sofort am Handy an, statt dass die App alle 3 Sekunden nachfragt

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Das Fortschritts-Fenster zählte höchstens 30 fertige Dateien und begann bei vielen kleinen Dateien immer wieder von vorn |

</details>

## 0.2.0

- Fortschritt beim Übertragen: am PC ein kleines Fenster über dem Infobereich, am Handy eine Karte in der App und im Hintergrund eine Benachrichtigung; verschwindet von selbst und lässt sich abschalten
- Rechtsklick-Menü und Klick-Übersicht am PC im Air-Design, mit laufender Übertragung, Geschwindigkeit und „Anhalten“ direkt im Menü
- Verlauf am PC und am Handy leerbar; der Papierkorb am Handy zeigt Anzahl und Größe und lässt sich von Hand leeren
- Neue Filter Musik und Archive und eigene Symbole je Dateiart (abgeglichen wird weiterhin jedes Format)
- Neues App-Icon am Handy: die Pfeile ohne das kleine G, größer und in allen Icon-Formen sauber

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Ein Klick aufs Symbol im Infobereich oder auf „Einstellungen“ ließ das Programm abstürzen; unerwartete Fehler beenden es jetzt nicht mehr, sondern landen in fehler.log |

</details>

## 0.1.0

- Erste Version: ein Ordner am PC und einer am Handy bleiben im eigenen WLAN gleich, in beide Richtungen, ohne Cloud und Konto
- Koppeln wie bei Bluetooth: Das Handy findet den PC, an beiden steht dieselbe Zahl, verschlüsselt und nur mit gekoppelten Geräten
- Abgleich sofort beim Verbinden mit dem WLAN und bei offener App, sonst etwa alle 15 Minuten im Hintergrund; abgebrochene Übertragungen laufen weiter
- Handy-App im eigenen Air-Design: Datei-Explorer mit Vorschaubildern, Verlauf, „Teilen › Gimbo Air“ und frei wählbarer Ordner
- PC-Programm im Infobereich mit Klick-Übersicht, Anhalten, Geräteliste und Setup ohne Administratorrechte
- Gelöschtes kommt in den Papierkorb, bei gleichzeitigen Änderungen bleiben beide Fassungen, viele Löschungen auf einmal werden erst nachgefragt
