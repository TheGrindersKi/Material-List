# Material List

Client-seitige Fabric-Mod für Minecraft 26.3. Sie importiert Materiallisten aus Litematica,
verknüpft Sammelkisten mit einer Liste und zeigt, wie viel schon bereitliegt und was noch fehlt.
Dazu kommt ein Rechner für Stacks und Shulkerboxen. Auf dem Server muss nichts installiert werden.

![Kiste mit Seitenpanel](docs/screenshots/chest-panel.png)

## Installation

1. Fabric Loader 0.20.1 für Minecraft 26.3 installieren.
2. Fabric API 0.169.0+26.3 und `material-list-<version>.jar` in den `mods`-Ordner legen.
   Direkter Download der neuesten Version:
   [material-list-latest.jar](https://github.com/TheGrindersKi/Material-List/raw/downloads/material-list-latest.jar)
   (alle Versionen auf dem Branch [downloads](../../tree/downloads)).
3. Fertig. Der Server (Paper) braucht nichts davon.

## Bedienung

| Taste | Funktion |
| --- | --- |
| **M** | Hauptfenster mit allen Listen öffnen |
| **K** | Kiste, Fass oder Shulkerbox im Fadenkreuz mit der aktiven Liste verknüpfen oder lösen |
| **H** | Übersicht (HUD) oben links ein- oder ausblenden |
| **N** | Stack-Rechner öffnen |

Alle Tasten lassen sich unter Optionen → Steuerung → „Material List“ ändern.

### 1. Liste importieren

In Litematica die Materialliste öffnen und auf **Export** klicken (mit Umschalt als CSV).
Dann ingame **M** → **Importieren …**. Das Fenster findet die Datei von selbst in
`config/litematica/`, `config/materiallist/import/`, `Downloads` und `schematics`.
Datei anklicken, Vorschau prüfen, Namen anpassen, **Als Liste importieren**.
Man kann die Datei auch einfach ins Minecraft-Fenster ziehen.

Item-Namen werden auf Deutsch und Englisch erkannt. Was nicht erkannt wird, steht rot in der
Liste und zählt nicht zum Fortschritt.

![Import](docs/screenshots/import.png)

### 2. Sammelkisten verknüpfen

Kiste öffnen: Rechts daneben erscheint das Panel mit Fortschritt und fehlenden Items.
**Als Sammelkiste nutzen** verknüpft sie mit der aktiven Liste (alternativ **K** im Blick
auf die Kiste). Mit ◀ ▶ im Panel wechselt man die Liste.

- Eine Liste kann beliebig viele Kisten haben, eine Kiste gehört aber nur zu einer Liste.
- Doppelkisten zählen als eine Kiste.
- Shulkerboxen zählen doppelt mit: als eigener Behälter und mit ihrem Inhalt, wenn sie in
  einer Sammelkiste liegen.
- Gezählt wird beim Öffnen und Schließen der Kiste. Das eigene Inventar zählt nicht.
- Items im Inventar, die noch fehlen, werden in der Kistenansicht grün markiert.
- Die Liste im Panel scrollt mit dem Mausrad, wenn sie nicht ganz hineinpasst.
- Verknüpfte Kisten der aktiven Liste werden in der Welt blau umrandet (in den
  Einstellungen abschaltbar).

![Übersicht und markierte Kisten](docs/screenshots/world.png)

### 3. Fortschritt ansehen

**M** zeigt pro Liste: Gesamtfortschritt, je Item benötigt, in Kisten und fehlend.
Suchen, nach „Fehlend“ oder „Fertig“ filtern und sortieren geht oben. Maus über einer Zeile
zeigt die Mengen in Shulkerboxen und Stacks, Rechtsklick öffnet sie im Rechner.

![Hauptfenster](docs/screenshots/main.png)

### 4. Stack-Rechner

**N** oder Rechner-Knopf. Versteht Eingaben wie `3500`, `4*64`, `2 sb + 5 st + 12` oder
`1dk` (Doppelkiste) und rechnet in Shulkerboxen, Stacks, Einzelkisten und Doppelkisten um.
Stackgröße 64, 16 oder 1 wählbar.

![Rechner](docs/screenshots/calculator.png)

### 5. Abgleich mit Litematica (optional)

Ist Litematica installiert, erscheint im Hauptfenster oben rechts ein Knopf:

- **Litematica …** verknüpft die Liste mit einer geladenen Platzierung.
- **Abgleichen** zählt danach alle richtig gesetzten Blöcke der Platzierung als erledigt. Die Zahlen
  sind dieselben wie in Litematicas eigener Materialliste: falsche Blöcke zählen nicht, und der
  Abgleich wartet, bis alle Chunks der Platzierung geladen sind (also in der Nähe der Baustelle
  bleiben). Umschalt+Klick wählt eine andere Platzierung.
- Die Tabelle bekommt die Spalte **Verbaut**. Noch zu sammeln ist dann
  benötigt − verbaut − in Sammelkisten.
- Im Import-Fenster erstellt **Aus Litematica …** eine Liste direkt aus einer Platzierung, ganz
  ohne Export.
- Für den Abgleich per Taste gibt es unter Steuerung „Liste mit Litematica abgleichen“
  (ohne Vorbelegung).

![Abgleich](docs/screenshots/synced.png)

### 6. Einstellungen

Im Hauptfenster unten **Einstellungen …**. Für die Übersicht oben links:

- **Anzeigen**: an oder aus (auch mit **H**).
- **Mengen anzeigen als**: `Zahl` (3.308) oder `Shulker + Stacks` (1 SB + 24 St + 44).
- **Anzahl Einträge**: wie viele fehlende Items sie zeigt, 1 bis 30. Mit − und +,
  Mausrad oder Umschalt für 5er-Schritte.

Unter **Kistenansicht** schaltet man das Panel neben Kisten ein oder aus. Das geht auch direkt
in der Kiste: **×** oben rechts im Panel blendet es aus, **+** am Rand der Kiste wieder ein.
Unter **Allgemein** gibt es **Erledigtes ausblenden** (Übersicht und Kistenpanel zeigen dann nur,
was noch fehlt) und die Markierung der Sammelkisten in der Welt. Oben links läuft
eine Vorschau mit, damit man sofort sieht, wie es aussieht.

![Einstellungen](docs/screenshots/settings.png)

### Wo die Daten liegen

Pro Server in `config/materiallist/servers/<server-adresse>.json`, im Einzelspieler in
`singleplayer.json`. Die Einstellungen gelten für alle Server und liegen in
`config/materiallist/settings.json`. Gespeichert wird automatisch.

## Neue Version veröffentlichen

Version in `gradle.properties` erhöhen, pushen, dann auf GitHub unter Releases ein Release
mit dem Tag `v<version>` anlegen. Die Pipeline baut, testet und hängt die Jar an.

## Bauen

Voraussetzung: Java 25.

```
./gradlew build
```

Die fertige Mod liegt danach in `build/libs/`. Jeder Push baut die Mod auch per GitHub Actions;
das Ergebnis lässt sich dort unter „Artifacts“ herunterladen.

## Versionen

| Komponente | Version |
| --- | --- |
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Loom | 1.19-SNAPSHOT |
| Gradle | 9.8.2 |

## Litematica-Exportformat

Litematica schreibt beim Klick auf „Export“ in der Materialliste eine Datei nach
`config/litematica/`: ohne Umschalt `material_list_<Datum>.txt`, mit Umschalt `.csv`.
Spalten: `Item | Total | Missing | Available | Total (sb) | Missing (sb)`.
Die Item-Namen stehen in der Spielsprache dessen, der exportiert hat. Die Mod gleicht sie
deshalb gegen Deutsch und Englisch ab.
