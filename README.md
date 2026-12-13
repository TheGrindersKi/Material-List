# Material List

Client-seitige Fabric-Mod für Minecraft 26.3. Sie importiert Materiallisten aus Litematica,
verknüpft Sammelkisten mit einer Liste und zeigt, wie viel schon bereitliegt und was noch fehlt.
Dazu kommt ein Rechner für Stacks und Shulkerboxen. Auf dem Server muss nichts installiert werden.

Konzept: siehe Projekt-Doc „Materiallisten-Mod: Konzept“.

## Stand

| Teil | Stand |
| --- | --- |
| Grundgerüst (Fabric 26.3, Loom, CI) | fertig |
| Import von Litematica-Exporten (.txt und .csv) | Logik fertig, getestet |
| Stack- und Shulker-Rechner | Logik fertig, getestet |
| Sammelkisten zuordnen und zählen | offen |
| Listen-Fenster ingame | offen |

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
