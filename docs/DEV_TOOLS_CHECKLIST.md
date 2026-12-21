# Development Tools Checklist

Checked on Day 1, then updated after installing Maven and JDK 21. Target versions are defined in [TECHNOLOGY_VERSIONS.md](TECHNOLOGY_VERSIONS.md).

| Tool | Required | Status | Detected | Notes |
|---|---|---|---|---|
| Java JDK | 21 LTS | Installed | Temurin 21.0.13.1 LTS | `JAVA_HOME` set to `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`. Java 24 may still exist on the machine; prefer 21 for MindCare. |
| Maven | 3.9.x | Installed | Apache Maven 3.9.9 | Installed at `C:\Tools\apache-maven-3.9.9`; `bin` added to User `PATH`. |
| Node.js | 20 LTS | Installed (version differs) | v22.19.0 | Usable for Day 1; prefer Node **20 LTS** for CI parity. |
| npm | with Node | Installed | 10.9.3 | OK |
| Docker | current stable | Installed | 29.6.2 | OK |
| Docker Compose | current stable | Installed | v5.3.1 | OK (`docker compose`) |
| Git | any recent | Installed | 2.52.0.windows.1 | OK |
| GitHub CLI (`gh`) | recommended | Installed | 2.97.0 | OK |
| Ollama | for AI phase | **Not installed** | — | Installer is ~2 GB; download was too slow on the current network. Install manually before the AI phase. |

## Verify commands

```bash
java -version
mvn -v
node -v
npm -v
docker -v
docker compose version
git --version
gh --version
ollama --version
```

Open a **new** terminal after installs so refreshed `PATH` / `JAVA_HOME` apply.

## Install links (remaining)

- **Ollama:** https://ollama.com/download  
  Or: `winget install Ollama.Ollama`

## Notes

- Maven uses JDK 21 when `JAVA_HOME` points at Temurin 21 (verified: `mvn -v` reports Java 21.0.13.1).
- Ollama is only required for the AI Service phase; it is not blocking Day 1 or early backend work.
