# AndroCoder

**Multi-Provider · Multi-Account · AI Coder** — eine native Android-App (Kotlin + Jetpack Compose), die mehrere KI-Anbieter und pro Anbieter mehrere Accounts/Keys verwaltet, lokal verschlüsselt speichert und als Chat- und Agenten-Coder funktioniert.

> Alle Builds laufen ausschließlich über **GitHub Actions**. Die APK wird als Artefakt erzeugt.

## Funktionen

- **Provider:** OpenAI, Anthropic, Gemini, DeepSeek, OpenRouter, NVIDIA NIM, Kilo Gateway, Self-hosted (OpenAI-kompatibel).
- **Multi-Account:** mehrere Keys pro Provider, Round-Robin-Rotation, Failover bei 429/5xx, Cooldown.
- **Chat:** Streaming-Antworten, Markdown + Code-Blöcke, Copy, Verlauf.
- **Projekte:** SAF-Ordnerimport, Datei-/Projekt-Kontext (RAG).
- **Agent-Modus:** autonomer Tool-Loop (Dateien lesen/schreiben/listen + Sandbox-Shell) mit Human-in-the-loop, Step-/Token-Budget.
- **UX:** Material 3, Dark/Light, dynamische Farbe, DE/EN-Strings, Barrierefreiheit.
- **Sicherheit:** API-Keys AES/GCM-verschlüsselt im Android Keystore, `allowBackup=false`.

## Build (GitHub Actions)

- Bei **Push/PR** auf `main`: `build.yml` baut eine Debug-APK und lädt sie als Artefakt hoch.
- Bei **Tag `v*`**: `release.yml` baut eine signierte Release-APK und veröffentlicht ein GitHub-Release.

### Release-Signing einrichten

Lege in den Repo-Secrets an:

| Secret | Bedeutung |
| --- | --- |
| `ANDROCODE_KEYSTORE_BASE64` | Base64 des Keystores |
| `ANDROCODE_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `ANDROCODE_KEY_ALIAS` | Key-Alias |
| `ANDROCODE_KEY_PASSWORD` | Key-Passwort |

## Architektur

`core` (Netzwerk, Krypto, Modelle) → `data` (Room, Provider-Clients, Repos) → `domain` (Provider-Abstraktion, Rotation, Fallback, Agent, RAG) → `ui` (Compose + ViewModels) → `di` (Hilt).

## Lizenz

MIT (Platzhalter — bitte anpassen).