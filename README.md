<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="README.en.md">English</a>

<img src="docs/icon.png" width="112" alt="Gimbo Air">

# Gimbo Air

**Dateien zwischen PC und Handy, ohne Kabel, Cloud und Konto.**

Ein Ordner am PC, einer am Handy, beide immer gleich · nur im eigenen WLAN · kostenlos, ohne Werbung und Tracking

[Download](../../releases/latest) · [So funktioniert's](#so-funktionierts) · [Schnell und sparsam](#schnell-und-sparsam) · [Funktionen](#funktionen) · [Einrichten](#einrichten) · [Bauen](#bauen) · [Änderungen](CHANGELOG.md)

<sub>Windows 10/11 (64 Bit) · Android ab 8 · Deutsch und Englisch</sub>

</div>

<p align="center"><img src="docs/handy-app.png" width="900" alt="Handy-App: Dateien, Verlauf, Auswahl, Einstellungen"></p>
<p align="center"><img src="docs/pc.png" width="760" alt="PC: Einstellungen und Infobereich"></p>

## So funktioniert's

1. **Am PC** Gimbo Air starten und einen Ordner wählen. Das Programm läuft still im Infobereich.
2. **Am Handy** die App öffnen. Sie findet den PC im WLAN von selbst; an beiden Geräten erscheint dieselbe Zahl, einmal bestätigen.
3. **Fertig.** Was du am PC in den Ordner legst, landet am Handy, und umgekehrt genauso. War ein Gerät aus, holt es alles nach, sobald beide wieder im selben WLAN sind, ohne dass du die App öffnest.

## Schnell und sparsam

Gimbo Air schickt die Dateien direkt von Gerät zu Gerät, ohne Umweg über einen Server im Internet. Damit ist das eigene WLAN die Grenze, nicht Gimbo Air.

- **Bis zu 8 Dateien gleichzeitig.** Viele kleine Dateien wie Fotos gehen dadurch um ein Vielfaches schneller als eine nach der anderen.
- **Sofort statt alle paar Minuten.** Mit „Immer verbunden“ ist eine Änderung am PC nach einem Augenblick am Handy, und umgekehrt.
- **Kein unnötiger Weg.** Kleine Dateien gehen ohne Rückfrage, große laufen nach einem Abbruch an der Stelle weiter, statt von vorn.
- **Riesige Ordner in einem Wimpernschlag.** Das Handy liest seinen Ordner mit einem einzigen Systemaufruf je Datei: 20.000 Dateien in 0,07 statt 9 Sekunden (gemessen am PC, mit identischem Ergebnis). Davon profitiert jeder Abgleich und der Kamera-Upload.
- **Flüssig auch bei tausenden Fotos.** Vorschaubilder entstehen höchstens drei gleichzeitig, schon besuchte Ordner sind sofort wieder da, und während einer Übertragung zeichnet die App höchstens zehnmal je Sekunde neu statt hunderte Male.
- **Nichts umsonst übertragen.** Wächst eine Datei am PC gerade (etwa eine Aufnahme), holt das Handy sie erst, wenn sie fertig ist, statt sie bei jedem Abgleich ganz zu laden und wegzuwerfen.
- **Keine Bremse eingebaut.** Fotos und Videos sind schon gepackt, darum packt Gimbo Air nichts nochmals ein. Eine einzelne große Datei schafft es lokal mit 350 bis 600 MB/s, schneller als jedes WLAN.

**Gemessen** mit 1500 Fotos zu je 40 KB und einer Verzögerung wie im WLAN (5 ms):

| Richtung | Vorher (eine nach der anderen) | Gimbo Air | |
|---|---:|---:|---|
| Handy → PC | 24 s | **2,3 s** | rund 10-mal schneller |
| PC → Handy | 9,9 s | **1,7 s** | rund 6-mal schneller |

<sub>Gemessen mit dem eingebauten Messtest (`BenchTest` in der Handy-App, Vergleich mit Version 0.2.0). Wie schnell es bei dir ist, hängt vor allem vom WLAN ab.</sub>

**Sofort da, und trotzdem kein Akkufresser.** „Immer verbunden“ ist so gebaut, dass das Handy fast nur schläft:

- **Der PC meldet sich, nicht das Handy.** Das Handy fragt nicht ständig nach, sondern lässt eine Leitung zum PC offen. Der PC antwortet, sobald sich etwas tut, sonst nur alle 4 Minuten ein kurzes Lebenszeichen. Das sind rund 360 kleine Lebenszeichen am Tag statt tausender Anfragen.
- **Unterwegs komplett still.** Ohne WLAN sucht Gimbo Air gar nicht erst nach dem PC, der Mobilfunk bleibt unberührt. Erst wenn Android „WLAN verbunden“ meldet, wacht die App wieder auf.
- **Nach dem Tiefschlaf sofort wieder da.** Geht der Bildschirm an oder gibt Android das Netz wieder frei, meldet sich das Handy gleich beim PC, statt erst eine Pause abzuwarten.
- **PC aus? Dann wird es ruhiger.** Ist der PC nicht erreichbar, fragt das Handy immer seltener, höchstens alle 2 Minuten. Ist er erreichbar, aber angehalten, wartet es eine halbe Minute, statt im Sekundentakt nachzufragen.
- **Neue Dateien meldet Android selbst.** Ein Ordner-Beobachter des Systems sagt Bescheid, wenn am Handy etwas dazukommt. Kein Durchsuchen im Takt.

## Funktionen

| Bereich | Was es tut |
|---|---|
| **Ordner** | Am PC und am Handy frei wählbar. Beide Seiten bleiben gleich, auch bei Änderungen, Unterordnern und Löschungen |
| **Koppeln** | Wie bei Bluetooth: Das Handy findet den PC im WLAN, an beiden Geräten steht dieselbe Zahl, einmal bestätigen. Kein Konto, kein QR-Code |
| **Abgleich** | Mit „Immer verbunden“ sofort in beide Richtungen, auch bei geschlossener App und nach einem Neustart (eine leise Daueranzeige hält Gimbo Air wach). Bis zu 8 Dateien gleichzeitig; abgebrochene Übertragungen laufen an der Stelle weiter |
| **Kamera-Upload** | Auf Wunsch gehen Fotos und Videos vom Handy (z. B. DCIM/Camera) von selbst zum PC, in einen eigenen Ordner (Bilder › Gimbo Air Kamera). Nur in diese Richtung: nichts kommt zurück aufs Handy, am Handy Gelöschtes bleibt am PC |
| **Handy-App** | Eine schlanke Zeile unter dem Titel zeigt mit farbigem Punkt, ob der PC verbunden ist, und beim Übertragen einen dünnen Balken. Datei-Explorer für den Air-Ordner mit Suche (auch in Unterordnern), Vorschaubildern (Videos mit Länge), Sortieren nach Name, Datum oder Größe, einstellbarer Größe bis hin zur Liste (− / + oder zwei Finger, überall auf der Fläche) und Filtern (Fotos, Videos, Musik, Dokumente, Archive; abgeglichen wird jedes Format). Lang drücken wählt aus: teilen, kopieren, verschieben, umbenennen, löschen. „+“ fügt Dateien, ganze Ordner mit Unterordnern oder einen neuen Ordner hinzu, „Teilen › Gimbo Air“ geht aus jeder App, auch mit Links und Text (landen als .txt). Der Knopf „Jetzt abgleichen“ dreht sich, bis alles durch ist, und sagt dann, was herauskam („Alles aktuell“, „3 Dateien abgeglichen“, „PC nicht erreichbar“). Dazu eine Kachel in den Schnelleinstellungen, die mit einem Tipp abgleicht |
| **Fortschritt** | Während einer Übertragung am PC ein kleines Fenster über dem Infobereich, am Handy oben in der App und im Hintergrund als Benachrichtigung. Verschwindet von selbst, auf beiden Seiten abschaltbar. Auch der Verlauf der letzten Übertragungen lässt sich an beiden Geräten abschalten |
| **PC** | Nur ein Symbol im Infobereich, ein farbiger Punkt zeigt verbunden, überträgt oder angehalten. Kommt etwas vom Handy, meldet Windows es kurz, ein Klick zeigt die Datei. Klick aufs Symbol zeigt Handy, laufende Übertragung, Ordner und die letzten Übertragungen, Rechtsklick ein kleines Menü mit Anhalten und Updates. Dazu eine Einstellungsseite; der Windows-Explorer ist die eigentliche Oberfläche, mit Rechtsklick › Senden an › Gimbo Air für Dateien und ganze Ordner |
| **Updates** | Die Handy-App meldet neue Versionen und installiert sie mit einem Tipp, ab Android 12 ohne weitere Rückfrage. Das PC-Programm prüft alle 6 Stunden und spielt Updates auf Wunsch selbst ein, nie mitten in einer Übertragung; auch Rechtsklick aufs Symbol › Nach Updates suchen. Beide installieren ein Update erst nach Prüfung der SHA-256-Prüfsumme und ihrer Signatur mit dem Gimbo-Schlüssel. Alle Neuerungen stehen in beiden Apps unter „Was ist neu“ (am PC in einem eigenen Fenster) |
| **Sicher** | Verschlüsselt (TLS), nur gekoppelte Geräte, kein Internet nötig. Gelöschtes landet am PC im Papierkorb (auf USB-Sticks und Netzlaufwerken, die keinen haben, und bei Dateien, die zu groß für den Windows-Papierkorb sind, in `.gimbo-papierkorb`, dort so lange wie eingestellt, Standard 30 Tage) und am Handy in `.gimbo-papierkorb`: wie lange, stellst du selbst ein, von sofort bis zu einem Jahr (Standard 30 Tage), von Hand leerbar. Schickt der Kamera-Upload ein anderes Foto mit schon vergebenem Namen, bleiben am PC beide. Ändern sich beide Seiten gleichzeitig, bleiben beide Fassungen erhalten, und der Verlauf zeigt es. Ist das Handy voll, kommt, was noch passt, der Rest wartet. Fehlen auf einmal sehr viele Dateien, fragt die App nach, bevor sie löscht |

## Einrichten

1. **PC:** `Gimbo-Air-Setup-….exe` aus [Releases](../../releases/latest) ausführen (ohne Administratorrechte). Beim ersten Start fragt Windows, ob Gimbo Air ins Netzwerk darf: für **private Netzwerke zulassen**, sonst findet das Handy den PC nicht.
2. **Handy:** `Gimbo-Air-….apk` aus [Releases](../../releases/latest) am Handy öffnen und installieren (beim ersten Mal das Installieren aus dieser Quelle erlauben). Beim ersten Start zeigt die App eine **Einrichtung** mit allem, was sie braucht: **Zugriff auf alle Dateien** (damit der Air-Ordner frei wählbar ist), Benachrichtigungen, Akku ohne Einschränkungen, Updates installieren und bei Xiaomi den Autostart. Jede Erlaubnis einmal bestätigen, danach fragt die App nie wieder; Dateien verlassen dabei nie dein WLAN.
3. Am Handy **PC suchen**, die Zahl an beiden Geräten vergleichen und bestätigen. Standardordner: `C:\Users\<Name>\Gimbo Air` am PC und `Gimbo Air` im Handyspeicher, beide jederzeit änderbar.

> Zeigt Windows eine SmartScreen-Warnung: *Weitere Informationen* → *Trotzdem ausführen*. Warnt Play Protect am Handy: *Trotzdem installieren*. Gimbo Air ist quelloffen und nicht mit einem gekauften Zertifikat signiert, darum kennen Windows und Google es noch nicht. Die Prüfsummen (SHA-256) aller Dateien stehen in den Release-Notizen, seit 1.2.0 zusätzlich mit dem Gimbo-Schlüssel signiert.

**Xiaomi, Redmi, Poco (HyperOS/MIUI):** Das System legt Apps im Hintergrund besonders gern schlafen. Die Einrichtung führt darum auch zu **Autostart** und **Akku** („Keine Einschränkungen“ wählen); später jederzeit unter **Einstellungen › Berechtigungen**.

**Gut zu wissen:** Der PC muss an sein und Gimbo Air laufen (das Setup trägt es in den Autostart ein). Löschst du am Handy, wandert die Datei am PC in den Papierkorb, und umgekehrt. Für Updates braucht das PC-Programm Zugang zu GitHub; eine Firewall, die ausgehende Verbindungen sperrt, muss Gimbo Air das erlauben.

**Handy findet den PC nicht, obwohl beide im selben WLAN sind?** Fast immer sperrt die Firewall am PC. Gimbo Air muss im privaten Netzwerk eingehende Verbindungen annehmen dürfen (normalerweise TCP 47820 und UDP 47821; am einfachsten die Regel für das Programm selbst). Das gilt auch für eigene Firewalls wie Gimbo Wall: Ist sie beendet, greift wieder die Windows-Firewall mit ihren eigenen Regeln.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Air"></p>

## Lizenz und Rechtliches

- **Lizenz:** Gimbo Air steht unter der [MIT-Lizenz](LICENSE). Nutzen, ändern und weitergeben ist erlaubt, solange der Copyright-Hinweis erhalten bleibt. Die Software wird ohne Gewähr bereitgestellt.
- **Drittanbieter:** Die Handy-App enthält AndroidX und Jetpack Compose von Google (Apache-2.0), das PC-Programm die .NET-Laufzeit (MIT).
- **Datenschutz:** Keine Telemetrie, kein Konto, keine Cloud. Die Dateien gehen nur direkt zwischen deinen Geräten im eigenen Netzwerk.

## Bauen

**Windows** (.NET 10 SDK):

```powershell
dotnet publish windows/GimboAir.App -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=none -o publish
```

Ergebnis: `publish\GimboAir.exe`. Einstellungen liegen unter `%APPDATA%\Gimbo Air`. Setup: `iscc windows\installer\GimboAir.iss` (Inno Setup 6).

**Android** (JDK 17 und Android SDK, Pfad in `android/local.properties`):

```powershell
cd android; ./gradlew assembleRelease
```

Ergebnis: `android/app/build/outputs/apk/release/app-release.apk`.

---

<div align="center"><sub>Entwickelt von <a href="https://github.com/Hiarni">Hiarni</a> · <a href="LICENSE">MIT-Lizenz</a></sub></div>
