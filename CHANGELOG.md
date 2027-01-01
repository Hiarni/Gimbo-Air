<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="CHANGELOG.en.md">English</a>

<img src="docs/icon.png" width="72" alt="Gimbo Air">

# Änderungen

**Alle Neuerungen in Gimbo Air, die neueste Version zuerst.**

[README](README.md)

</div>

## 1.5.2

- Vorschaubilder am Handy sind jetzt scharf, auch bei hohen Screenshots, Panoramen und Videos
- Große Dateien: nach einem WLAN-Abriss geht es an derselben Stelle weiter, und was du währenddessen verschiebst oder löschst, wird nicht mehr umsonst geschickt
- Steckt am PC ein anderer Stick oder fehlt der Air-Ordner, löscht das Handy nichts und sagt, woran es liegt
- Kamera-Upload: schon gesicherte Fotos und Videos gehen nicht noch einmal zum PC, und der erste große Upload hält andere Dateien nicht mehr auf

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-19.svg" alt="19 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Dateien-F59E0B?style=flat-square" alt="Dateien"></picture> | Vorschaubilder sind jetzt scharf: Sie werden passend zur Kachelgröße geladen, auch bei hohen Screenshots, Panoramen und Videos |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Wird eine große Datei verschoben, gelöscht oder geändert, während sie übertragen wird, bricht die Übertragung gleich ab, statt sie erst ganz zu schicken und dann zu löschen (beide Seiten brauchen die neue Version) |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Große Dateien gehen nach einem WLAN-Abriss gleich an der unterbrochenen Stelle weiter, auch wenn der PC den Abriss noch nicht bemerkt hat, und hängen nicht mehr minutenlang, wenn der PC einschläft |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Eine defekte oder gesperrte Datei hält den restlichen Abgleich nicht mehr auf |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Freier Platz wird richtig gerechnet: Eine halb geladene Datei zählt nur noch mit dem Rest, und mehrere große Uploads gleichzeitig füllen das PC-Laufwerk nicht mehr |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Reste abgebrochener Übertragungen belegen keinen Speicher mehr, und ein Konflikt bei einer großen Datei lädt sie nicht bei jedem Versuch neu |
| <picture><img src="https://img.shields.io/badge/Kamera-EC4899?style=flat-square" alt="Kamera"></picture> | Wurde ein Foto am Handy gelöscht und danach abgeglichen, ersetzt ein neues mit demselben Namen am PC nicht mehr das alte |
| <picture><img src="https://img.shields.io/badge/Kamera-EC4899?style=flat-square" alt="Kamera"></picture> | Nach neuem Koppeln oder einem Wechsel auf den Ordner darüber gehen schon gesicherte Fotos und Videos nicht noch einmal zum PC |
| <picture><img src="https://img.shields.io/badge/Kamera-EC4899?style=flat-square" alt="Kamera"></picture> | Ausschalten stoppt den laufenden Kamera-Upload, Einschalten nimmt wieder den gewählten Ordner, und der erste große Upload hält andere Dateien nicht mehr auf |
| <picture><img src="https://img.shields.io/badge/Kamera-EC4899?style=flat-square" alt="Kamera"></picture> | Fehlt der Kamera-Ordner am Handy, steht das jetzt da, statt dass still nichts mehr gesichert wird |
| <picture><img src="https://img.shields.io/badge/Ordner-F97316?style=flat-square" alt="Ordner"></picture> | Steckt am PC ein anderer Stick unter demselben Buchstaben oder wurde der Air-Ordner neu angelegt, löscht das Handy nichts mehr, sondern führt zusammen |
| <picture><img src="https://img.shields.io/badge/Ordner-F97316?style=flat-square" alt="Ordner"></picture> | Fehlt der Air-Ordner am PC, sagt das Handy genau das statt „nicht erreichbar“, und die Fotos werden trotzdem gesichert |
| <picture><img src="https://img.shields.io/badge/Ordner-F97316?style=flat-square" alt="Ordner"></picture> | Ein Ordner, den das Handy gerade nicht lesen kann, gilt nicht mehr als gelöscht |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Entkoppeln gilt sofort auf beiden Seiten, auch wenn der PC angehalten ist oder gerade eine Datei läuft |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Gleich große Dateien mit verschiedenem Inhalt werden nach neuem Koppeln erkannt, beide Fassungen bleiben |
| <picture><img src="https://img.shields.io/badge/Hintergrund-64748B?style=flat-square" alt="Hintergrund"></picture> | Nach einem Abbruch oder PC-Neustart geht der Abgleich von selbst weiter, und das Handy schläft dabei bei ausgeschaltetem Bildschirm nicht mehr ein |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Handy: Wird die Installations-Rückfrage verlassen oder erscheint sie nicht, bleibt der Knopf und zeigt sie erneut |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | PC: Automatische Updates warten, bis nichts mehr übertragen wird und kein Fenster offen ist, und versuchen es ohne Netz bald noch einmal statt erst nach Stunden |
| <picture><img src="https://img.shields.io/badge/Ordner-F97316?style=flat-square" alt="Ordner"></picture> | Liegt der Air-Ordner auf einem ausgeschalteten NAS, startet Gimbo Air am PC trotzdem sofort, und Fotos und Entkoppeln funktionieren weiter |

</details>

## 1.5.1

- Dateien mit gleichem Namen, die gleichzeitig ankommen, überschreiben sich nicht mehr: beide bleiben
- Die Handy-App passt jetzt auch mit großer Schrift, auf kleinen Bildschirmen und bei geteiltem Bildschirm
- Die Fenster am PC passen auch bei hoher Skalierung und auf kleinen Bildschirmen

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-11.svg" alt="11 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Kommen zwei Dateien mit gleichem Namen gleichzeitig an, z. B. beim Teilen, bleiben beide erhalten |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Die Vergleichszahl ist auch auf kleinen Bildschirmen und bei geteiltem Bildschirm gleich und immer ganz zu sehen |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Ändert sich während des Teilens die Schriftgröße oder wird eine Tastatur verbunden, wird nichts doppelt kopiert |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Große Schrift und kleine Handys: „Löschen“ und die anderen Knöpfe der Auswahl-Leiste sind immer ganz zu sehen |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Der Zustand neben dem PC-Namen, z. B. „3 nicht übertragen“, wird nicht mehr abgeschnitten |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Datei- und Ordnernamen auf kleinen Kacheln sind nicht mehr unten abgeschnitten |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Einstellungen: Bei großer Schrift stehen Knöpfe unter dem Text, statt ihn zusammenzudrücken |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Auswahl und laufendes Koppeln bleiben, wenn man die Schriftgröße ändert |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Das Einstellungsfenster passt auch bei 200 % Skalierung auf den Bildschirm |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Das Infofenster ragt auf kleinen Bildschirmen nicht mehr oben hinaus |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Deinstallieren räumt auch einen halben Update-Download weg |

</details>

## 1.5.0

- Koppeln ist sicherer: Die Vergleichszahl schützt auch vor einem Gerät, das sich im WLAN dazwischenschaltet. Neu koppeln geht nur, wenn Handy und PC beide aktuell sind; bestehende Kopplungen bleiben
- Fehlende, umbenannte oder gesperrte Ordner löschen auf der anderen Seite nichts mehr
- Was sich nicht übertragen ließ, wird genannt, statt dass „alles aktuell“ dasteht

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-44.svg" alt="44 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Das Koppel-Fenster am PC lässt nicht mehr mit der Eingabetaste zu |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Am Handy abgebrochen: Das Fenster am PC schließt sich, und der nächste Versuch klappt gleich |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Entkoppeln, Anhalten und Ordnerwechsel am PC gelten sofort, auch mitten in einem Abgleich |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Handy beim Koppeln aus dem WLAN: das Fenster am PC schließt nach 25 Sekunden |
| <picture><img src="https://img.shields.io/badge/Koppeln-14B8A6?style=flat-square" alt="Koppeln"></picture> | Doppelt auf den PC getippt: das Koppeln läuft trotzdem weiter |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Am PC gespeichert, während das Handy noch andere Dateien schickt: Beide Fassungen bleiben, statt dass die vom PC im Papierkorb landet |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Eine Datei, die der PC nicht ablegen kann (Laufwerk voll, über 4 GB auf einem FAT32-Stick, kein Schreibrecht), hält den Abgleich nicht mehr auf |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Air-Ordner am PC umbenannt oder Laufwerk nicht da: Er wird nicht mehr leer neu angelegt, das Handy behält alle Dateien |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Ein Unterordner, den Windows gerade nicht lesen lässt, gilt am Handy nicht mehr als gelöscht |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | USB-Stick oder Netzlaufwerk wieder angesteckt: Änderungen kommen wieder sofort am Handy an |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Dateien mit sehr langem Pfad (ab 260 Zeichen) lassen sich vom Handy aus löschen und ersetzen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Eine abgebrochene Verbindung kann den PC nicht mehr unerreichbar machen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Viele Dateien unterwegs gelöscht oder einen großen Ordner umbenannt: Der PC übernimmt es später ohne Rückfrage |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Am PC gelöscht, am Handy im selben Moment bearbeitet: Die bearbeitete Datei bleibt |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Große Datei auf beiden Seiten geändert und am Handy zu wenig Platz: Alles andere wird trotzdem abgeglichen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | WLAN bricht genau nach dem Übertragen ab: keine doppelte Datei „(PC)“ mit gleichem Inhalt mehr |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Dateien, die sich nicht übertragen lassen, werden mit Namen genannt statt „Alles aktuell“; unzulässige Namen werden beim Hinzufügen angepasst |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Ordner während eines Abgleichs gewechselt: Der neue wird gleich danach abgeglichen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Dateien, die am PC gerade gesperrt sind, werden am Handy beim Namen genannt statt „alles aktuell“ |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Anderer Ordner gewählt, während ein Netzlaufwerk nicht antwortet: am Handy wird nichts gelöscht |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Air-Ordner am Handy umbenannt oder gelöscht: am PC bleibt alles, das Handy lädt es neu |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Namen, die sich nur in Groß- und Kleinschreibung unterscheiden, werden abgeglichen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Hilfsdateien wie Thumbs.db oder desktop.ini am Handy werden still ausgelassen |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | „Trotzdem abgleichen“ wirkt auch, wenn gerade ein Abgleich läuft |
| <picture><img src="https://img.shields.io/badge/Abgleich-8B5CF6?style=flat-square" alt="Abgleich"></picture> | Datei am Handy gelöscht, die am PC anders groß- und kleingeschrieben ist: sie kommt nicht mehr zurück |
| <picture><img src="https://img.shields.io/badge/Kamera--Upload-F59E0B?style=flat-square" alt="Kamera-Upload"></picture> | PC gewechselt, während noch Fotos hochgeladen werden: Der neue PC bekommt trotzdem alle |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Drehen und Wechsel zwischen Hell und Dunkel behalten Ordner, Auswahl und ein laufendes Koppeln |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Über „+“ hinzugefügte Dateien sind sofort zu sehen, auch ohne PC; klappt etwas nicht, steht es da |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Ordner öffnen immer oben, zurück geht es an die alte Stelle |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Sehr viele Dateien auf einmal teilen beendet die App nicht mehr |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Suche › „Alle“ › Löschen oder Verschieben klappt auch, wenn ein Ordner und Dateien darin gewählt sind |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bricht das Kopieren ab (Speicher voll), geht keine halbe Datei mehr an den PC |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Kachel und Benachrichtigung sagen, wenn Dateien nicht übertragen wurden |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Querformat auf schmalen Handys: „Löschen“ und „Einstellungen“ sind nicht mehr abgeschnitten |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Geteilte Links mit Vorschaubild kommen als Link an, nicht nur als Bild |
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Andere Apps können über „Teilen“ keine privaten Daten von Gimbo Air mehr abgreifen |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Das Fenster am Symbol zeigt „verbunden“, solange das Handy wirklich da ist |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Abgebrochene Übertragungen heißen im Fortschritt „unterbrochen“ statt „fertig“ |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Die Einstellungen am PC öffnen sofort, auch wenn ein Netzlaufwerk gerade nicht da ist |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Deinstallieren beendet Gimbo Air und entfernt auch den Eintrag „Senden an“ |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Ist die Einstellungsdatei beim Start kurz gesperrt, gehen Kopplungen und Ordner nicht mehr verloren |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Automatische Updates warten auch dann, wenn während des Ladens eine Übertragung beginnt |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Schreibgeschützte Dateien verschwinden jetzt auch aus dem Papierkorb von Gimbo Air |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | „Ändern“ öffnet die Ordnerauswahl auch, wenn das bisherige Netzlaufwerk nicht da ist |

</details>

## 1.4.0

- Querformat und Tablet: Seitenleiste mit „+“, nichts liegt mehr unter Notch oder Systemleisten
- Mehr Platz genutzt: mehr Spalten im Raster, Verbinden, Einrichten und Ordnerwahl zweispaltig

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-2.svg" alt="2 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Ein langer Ordnerpfad über den Dateien bleibt einzeilig und lässt sich seitlich wischen, der aktuelle Ordner ist immer zu sehen |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Seitenleiste im Querformat: „Einstellungen“ wird bei großer Systemschrift kleiner statt abgeschnitten |

</details>

## 1.3.4

- Neue Lizenz: GPL-3.0 (Versionen bis 1.3.3 bleiben MIT)
- Mit den neuesten Android-Bibliotheken gebaut

## 1.3.3

- Einstellungen am PC in zwei Spalten, alles auf einen Blick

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

- Papierkorb am PC einstellbar: Aufbewahrung, Öffnen und Leeren

## 1.3.1

- Ruhigere, einfarbige Knöpfe und Schalter am Handy und am PC

## 1.3.0

- Viel schneller bei großen Ordnern, flüssig auch bei tausenden Fotos
- Papierkorb am Handy: Aufbewahrung von sofort bis ein Jahr
- „Jetzt abgleichen“ zeigt, was herauskam; Fingerzoom überall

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

- Einmalige Einrichtung aller Berechtigungen am Handy
- Updates ab Android 12 ohne erneute Rückfrage

## 1.2.3

- Handy verbindet sich nach dem Tiefschlaf wieder von selbst

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Nach dem Tiefschlaf verbindet sich das Handy wieder von selbst, sobald das Netz frei ist oder der Bildschirm angeht, statt erst nach Minuten oder gar nicht |

</details>

## 1.2.2

- Neues Icon ohne das kleine G

## 1.2.1

- Schlanke Verbindungszeile am Handy, mehr Platz für Dateien

## 1.2.0

- Updates mit dem Gimbo-Schlüssel signiert und geprüft

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Das Update in der App prüfte die geladene Datei nur auf ihre Größe, jetzt auf ihre Prüfsumme |

</details>

## 1.1.2

- Klick aufs Tray-Symbol klappt auch nach Tagen, Fortschritt am Handy nur einmal

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-2.svg" alt="2 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Lief Gimbo Air einige Tage ohne Fenster, konnte ein Klick aufs Symbol mit einer Fehlermeldung scheitern, bis zum Neustart des Programms |
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei offener App stand der Fortschritt doppelt: oben in der Karte und zusätzlich in einer schwebenden Karte unten |

</details>

## 1.1.1

- Flüssig bei großen Ordnern, abgebrochene Übertragungen werden aufgeräumt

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

- Meldung am PC bei neuen Dateien, Symbol mit Zustand
- Sortieren, Listenansicht und Videolänge am Handy
- Kachel in den Schnelleinstellungen

## 1.0.0

- Kamera-Upload vom Handy zum PC
- Suche, sichtbare Konflikte und Abgleich bei vollem Speicher

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Teilen-EC4899?style=flat-square" alt="Teilen"></picture> | Wechselte man während des Übernehmens in eine andere App, brach das Teilen ab und die Datei fehlte |

</details>

## 0.4.8

- Neues Handy-Icon ohne Rand, Dateien größer oder kleiner zeigen

## 0.4.7

- Handy-App lässt sich wieder über die vorige Version installieren

## 0.4.6

- Teilen › Gimbo Air nimmt auch Links und Text an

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

- Verlauf abschaltbar, alle Versionen am PC in eigenem Fenster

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

- Updates direkt am Tray-Symbol

## 0.4.3

- Info-Karte mit GitHub-Link in den Einstellungen

## 0.4.2

- Changelog in beiden Apps eingebaut

## 0.4.1

- „Immer verbunden“ schont den Akku

## 0.4.0

- Auswählen, teilen, kopieren, verschieben, umbenennen und löschen am Handy
- Ganze Ordner senden
- „Immer verbunden“ gleicht auch im Hintergrund ab
- Updates in beiden Apps

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Handy-10B981?style=flat-square" alt="Handy"></picture> | Bei geschlossener App kam auf manchen Handys (z. B. Xiaomi mit HyperOS) nichts an, weil das System den Abgleich im Hintergrund schlafen legte |

</details>

## 0.3.0

- Bis zu 8 Dateien gleichzeitig, Änderungen sofort am Handy

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Das Fortschritts-Fenster zählte höchstens 30 fertige Dateien und begann bei vielen kleinen Dateien immer wieder von vorn |

</details>

## 0.2.0

- Fortschritt beim Übertragen auf beiden Seiten
- Verlauf und Papierkorb leerbar, neue Filter und neues App-Icon

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Ein Klick aufs Symbol im Infobereich oder auf „Einstellungen“ ließ das Programm abstürzen; unerwartete Fehler beenden es jetzt nicht mehr, sondern landen in fehler.log |

</details>

## 0.1.0

- Erste Version: ein Ordner am PC und am Handy bleiben im WLAN gleich
- Koppeln wie bei Bluetooth, verschlüsselt
