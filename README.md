<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="README.en.md">English</a>

<img src="docs/icon.png" width="112" alt="Gimbo Air">

# Gimbo Air

**Dateien zwischen PC und Handy, ohne Kabel, Cloud und Konto.**

Ein Ordner am PC, einer am Handy, beide immer gleich · nur im eigenen WLAN · kostenlos, ohne Werbung und Tracking

![Version](https://img.shields.io/github/v/release/Hiarni/Gimbo-Air?label=Version&color=5b6cff)
![Windows](https://img.shields.io/badge/Windows-10%2F11-0078d4?logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0naHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmcnIHZpZXdCb3g9JzAgMCAyNCAyNCcgZmlsbD0nd2hpdGUnPjxwYXRoIGQ9J00zIDNoMThhMSAxIDAgMCAxIDEgMXYxMmExIDEgMCAwIDEtMSAxaC03djJoM3YySDd2LTJoM3YtMkgzYTEgMSAwIDAgMS0xLTFWNGExIDEgMCAwIDEgMS0xem0xIDJ2MTBoMTZWNXonLz48L3N2Zz4%3D&logoColor=white)
![Android](https://img.shields.io/badge/Android-8%2B-3ddc84?logo=android&logoColor=white)
![.NET](https://img.shields.io/badge/.NET_10-WPF-512bd4?logo=dotnet&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7f52ff?logo=kotlin&logoColor=white)
![Lizenz](https://img.shields.io/badge/Lizenz-GPL--3.0-f5a623)

[**Herunterladen**](../../releases/latest) · [**Alle Versionen**](../../releases) · [**Änderungen**](CHANGELOG.md)

<sub>Windows 10/11 (64 Bit), Setup oder portable ZIP · Android ab 8 · Deutsch und Englisch</sub>

</div>

<p align="center"><img src="docs/handy-app.png" width="900" alt="Handy-App: Dateien, Verlauf, Auswahl, Einstellungen"></p>
<p align="center"><img src="docs/pc.png" width="900" alt="PC: Einstellungen und Infobereich"></p>

## Schnellstart

1. **PC:** [Setup](../../releases/latest) ausführen (ohne Adminrechte) oder die portable ZIP entpacken (eine einzige EXE), Ordner wählen. Fragt Windows nach dem Netzwerk: für **private Netzwerke zulassen**.
2. **Handy:** [APK](../../releases/latest) installieren und öffnen. Die Einrichtung fragt einmal alle Berechtigungen ab, bei Xiaomi auch Autostart und Akku.
3. **PC suchen**, an beiden Geräten dieselbe Zahl bestätigen. Fertig: Was in einem Ordner landet, ist gleich auch im anderen.

> SmartScreen-Warnung: *Weitere Informationen* → *Trotzdem ausführen*. Play Protect: *Trotzdem installieren*. Gimbo Air hat kein gekauftes Zertifikat; Updates sind mit dem Gimbo-Schlüssel signiert.

<p align="center"><img src="docs/handy-start.png" width="900" alt="Handy-App: Einrichten, Koppeln mit Vergleichszahl, Hinzufügen, große Schrift"></p>

## Schnell und sparsam

Die Dateien gehen direkt von Gerät zu Gerät, ohne Server im Internet. Die Grenze ist dein WLAN, nicht Gimbo Air.

- **Bis zu 8 Dateien gleichzeitig**, große laufen nach einem Abbruch an der Stelle weiter. Verschiebst oder löschst du eine Datei, während sie übertragen wird, bricht die Übertragung gleich ab, statt sie umsonst zu schicken.
- **Sofort statt alle paar Minuten:** Mit „Immer verbunden“ ist eine Änderung nach einem Augenblick auf dem anderen Gerät.
- **Riesige Ordner in einem Wimpernschlag:** 20.000 Dateien in unter einer statt rund 10 Sekunden eingelesen (Vergleich am PC gemessen).
- **Kein Akkufresser:** Der PC meldet sich, wenn sich etwas tut, sonst alle 4 Minuten ein Lebenszeichen. Ohne WLAN bleibt die App ganz still.

| 1500 Fotos zu je 40 KB | Eine nach der anderen | Gimbo Air | |
|---|---:|---:|---|
| Handy → PC | 24 s | **2,3 s** | rund 10-mal schneller |
| PC → Handy | 9,9 s | **1,7 s** | rund 6-mal schneller |

<sub>Eingebauter Messtest (`BenchTest`) mit 5 ms Verzögerung wie im WLAN.</sub>

## Funktionen

| Bereich | Was es tut |
|---|---|
| **Abgleich** | Ein Ordner je Seite, frei wählbar, in beide Richtungen samt Unterordnern und Löschungen, auch bei geschlossener App. Ohne „Immer verbunden“: sobald das Handy ins WLAN kommt, danach etwa alle 15 Minuten. „Jetzt abgleichen“ sagt, was herauskam |
| **Koppeln** | Wie bei Bluetooth: dieselbe Zahl an beiden Geräten bestätigen, kein Konto, kein QR-Code; Handy und PC brauchen dafür beide mindestens Version 1.5.0. Auch mehrere Handys an einem PC, alle mit demselben Ordner |
| **Kamera-Upload** | Fotos und Videos vom Handy gehen auf Wunsch von selbst in einen eigenen PC-Ordner, nur in diese Richtung: Was du am Handy löschst, bleibt am PC. Schon gesicherte Fotos gehen auch nach neuem Koppeln nicht noch einmal hinüber, und ein großer erster Upload lässt andere Dateien zwischendurch durch |
| **Dateien am Handy** | Datei-Explorer mit Suche, scharfen Vorschaubildern (auch für hohe Screenshots, Panoramen und Videos) und Filtern (Fotos, Videos, Musik, Dokumente, Archive), sortiert nach Name, Datum oder Größe; mit zwei Fingern zoomen, vom Raster bis zur Liste |
| **Auswählen** | Lang drücken, dann teilen, kopieren, verschieben, umbenennen oder löschen, auch ganze Ordner |
| **Hinzufügen** | „+“ holt Dateien oder ganze Ordner vom Handy oder legt einen neuen Ordner an; „Teilen › Gimbo Air“ aus jeder App, auch für Links und Text |
| **Jeder Bildschirm** | Handy hochkant, quer mit Seitenleiste, bei geteiltem Bildschirm, mit großer Schrift und auf dem Tablet; am PC passen die Fenster auch bei hoher Skalierung. Hell oder dunkel wie das System |
| **Fortschritt und Verlauf** | Am Handy in der App und als Benachrichtigung, am PC als kleines Fenster; der Verlauf lässt sich leeren oder ausschalten. Kachel in den Schnelleinstellungen am Handy |
| **PC** | Nur ein Symbol im Infobereich, dessen Punkt den Zustand zeigt; Klick zeigt die letzten Übertragungen, über den Rechtsklick lässt sich der Abgleich anhalten. Meldung bei neuen Dateien vom Handy, startet auf Wunsch mit Windows; im Explorer Rechtsklick › Senden an › Gimbo Air |
| **Papierkorb** | Am Handy bleibt Gelöschtes so lange wie eingestellt, von sofort bis ein Jahr; am PC landet es im Windows-Papierkorb. Wo es den nicht gibt (USB-Stick, Netzlaufwerk, sehr große Dateien), hebt Gimbo Air es selbst auf, ebenfalls so lange wie eingestellt |
| **Updates** | Signiert und geprüft, am PC auf Wunsch automatisch, am Handy mit einem Tipp; Changelog in beiden Apps |

<p align="center"><img src="docs/handy-quer.png" width="900" alt="Handy-App im Querformat (mit dem Hinweis, dass der Air-Ordner am PC fehlt) und auf dem Tablet"></p>
<p align="center"><img src="docs/pc-fenster.png" width="900" alt="PC: Was ist neu, Einstellungen auf kleinem Bildschirm, Koppeln, Rechtsklick-Menü, Fortschritt"></p>

## Was geht, was nicht

- **Geht:** jedes Dateiformat, ganze Ordner, sehr große Dateien, Tausende Fotos.
- **Beide Geräte im selben WLAN:** Unterwegs wartet alles, bis du wieder daheim bist. Der PC muss an sein und Gimbo Air laufen.
- **Ein PC je Handy** und ein Ordner je Seite.
- **Findet das Handy den PC nicht,** sperrt fast immer die Firewall: Gimbo Air braucht im privaten Netzwerk TCP 47820 und UDP 47821.
- **Xiaomi, Redmi, Poco:** Ohne Autostart und „Keine Einschränkungen“ beim Akku legt HyperOS die App schlafen.

## Darauf ist Verlass

- Verschlüsselt (TLS), nur gekoppelte Geräte, keine Cloud. Die Vergleichszahl beim Koppeln schützt auch vor einem Gerät, das sich im WLAN dazwischenschaltet.
- Ändern sich beide Seiten gleichzeitig, bleiben beide Fassungen, die vom PC mit „(PC)“ im Namen. Kommen zwei Dateien mit gleichem Namen gleichzeitig an, bleiben beide. Fehlen auf einmal sehr viele Dateien, fragt die App vor dem Löschen. Ist ein Ordner umbenannt, gesperrt oder gerade nicht da, wird auf der anderen Seite nichts gelöscht.
- Steckt am PC ein anderer USB-Stick oder wurde der Air-Ordner neu angelegt, führt Gimbo Air zusammen, statt am Handy zu löschen. Fehlt der Ordner, steht das am Handy, und Kamera-Fotos werden trotzdem gesichert.
- Was sich nicht übertragen ließ, meldet die App, statt „alles aktuell“ zu zeigen; „Jetzt abgleichen“ nennt den Namen. Ist der Speicher am Handy voll, wartet nur, was nicht mehr passt.
- Updates werden erst nach Prüfung von Prüfsumme und Signatur installiert, nie mitten in einer Übertragung.
- Kein Konto, keine Telemetrie. Verbindet sich nur mit GitHub (Updates); die Dateien selbst bleiben in deinem WLAN.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Air"></p>

## Lizenz

[GPL-3.0](LICENSE), ohne Gewähr: Wer Gimbo Air verändert weitergibt, muss den Quellcode unter derselben Lizenz offenlegen. Versionen bis 1.3.3 stehen unter MIT. Enthält AndroidX und Jetpack Compose von Google (Apache-2.0) und die .NET-Laufzeit (MIT), deren Bedingungen gelten. Nur für eigene Geräte und Netzwerke oder mit Erlaubnis verwenden.

## Bauen

**Windows** (.NET 10 SDK, fürs Setup zusätzlich Inno Setup 6 mit `iscc` im PATH):

```powershell
dotnet publish windows/GimboAir.App -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=none -o publish
Rename-Item publish/GimboAir.exe "Gimbo Air.exe"; Copy-Item LICENSE publish/LICENSE.txt
iscc windows\installer\GimboAir.iss
```

**Android** (JDK 21 oder neuer, Android SDK):

```powershell
cd android; ./gradlew assembleRelease
```

---

<div align="center"><sub>Entwickelt von <a href="https://github.com/Hiarni">Hiarni</a> · <a href="LICENSE">GPL-3.0</a></sub></div>
