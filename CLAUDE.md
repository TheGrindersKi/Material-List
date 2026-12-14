# Hinweise für Claude

- Bei jeder Änderung an der Mod (Fix, neue Funktion, Umbau) die Version in
  `gradle.properties` erhöhen, im selben Commit:
  - Fehlerbehebung: letzte Stelle (0.1.0 → 0.1.1)
  - neue Funktion oder sichtbare Änderung: mittlere Stelle (0.1.1 → 0.2.0)
- Jede Version kurz in `CHANGELOG.md` eintragen (auf Deutsch).
- Antworten und Texte für den Nutzer auf Deutsch.
- Gebaut und getestet wird über GitHub Actions (`build.yml`), inklusive Ingame-Test
  mit Screenshots auf dem Branch `ci-screenshots`.
- Downloads für den Nutzer immer als direkter Jar-Link, nie als ZIP (Actions-Artifact):
  `https://github.com/TheGrindersKi/Material-List/raw/downloads/material-list-<version>.jar`
  (die Pipeline legt die Jar nach jedem grünen Push auf `main` dort ab).
