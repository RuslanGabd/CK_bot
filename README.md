# CK Sport Center Telegram Bot

A Java bot that checks court availability on the CK Sport Center website and notifies subscribed Telegram users when matching slots become free.

- Subscriptions by sport, date and time range.
- Scheduled polling, grouped to avoid fetching the same page for each subscriber.
- Stored slot status to prevent repeated notifications.
- SQLite by default; optional PostgreSQL profile.

Built with **Java 21**, Spring Boot 3.5, Spring Data JPA, Jsoup, TelegramBots and Log4j2. This is a background bot; it does not serve a web page or expose an HTTP port.

## Build and test

Requires JDK **21 or newer**. Maven **3.9.9** is downloaded by the included wrapper; a separate Maven installation is unnecessary.

```sh
./mvnw clean verify
```

Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
```

The executable application is **`target/ckbot.jar`**. Tests use mocks and a temporary SQLite database; no Telegram token or live website access is needed.

## Local startup

1. Copy `.env.example` to `.env`.
2. Set `TELEGRAM_BOT_TOKEN` from BotFather and `TELEGRAM_BOT_USERNAME` to your bot username, without `@`.
3. Build the application, then run:

```sh
bash scripts/run-local.sh
```

The launcher reads `.env`, creates `data/` and `logs/`, and starts `target/ckbot.jar`. Alternatively, export the variables in your shell, create those directories and run `java -jar target/ckbot.jar` directly. Java itself does not load `.env`.

PowerShell after editing `.env`:

```powershell
Get-Content .env | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name, $value, 'Process')
}
New-Item -ItemType Directory -Force data, logs | Out-Null
java -jar target/ckbot.jar
```

Open your bot in Telegram and send `/start`. Live startup registers a long-polling session and requires a valid token and network access. Run only one polling instance per token.

## Docker

Requires Docker with BuildKit. No local Java or Maven installation is needed. Create and edit `.env` as above, then:

```sh
docker build -t ckbot .
docker run -d --name ckbot --restart unless-stopped --env-file .env \
  -v ckbot-data:/app/data -v ckbot-logs:/app/logs ckbot
docker logs -f ckbot
```

For PowerShell, put the `docker run` command on one line. The image builds the application from source and runs as UID 10001 with Java 21. Named volumes preserve SQLite data and logs when the container is replaced. `.env`, local databases and logs are excluded from the build context and Git.

```sh
docker stop ckbot
docker rm ckbot
```

These commands retain the named volumes. Rebuild the image after source changes; remove the old container and repeat `docker run` to use the new image.

## Check startup without external services

The `offline` profile disables Telegram registration and all scheduled polling/cleanup. It initializes the local database and keeps the process running, without sending notifications.

```sh
bash scripts/run-local.sh --spring.profiles.active=offline
```

For a repeatable check that creates its own temporary database, verifies schema creation, and stops its process afterward, use Python 3:

```sh
python3 scripts/smoke-test.py
# Also check the image, with container networking disabled:
python3 scripts/smoke-test.py --docker-image ckbot
```

GitHub Actions runs the Maven tests, JAR smoke check, Docker build and container smoke check. Automated checks do not exercise the real Telegram API or current CK website HTML.

## Configuration

| Variable | Purpose / default |
| --- | --- |
| `TELEGRAM_BOT_TOKEN` | Required for live polling; keep private |
| `TELEGRAM_BOT_USERNAME` | Required for live polling; omit `@` |
| `CK_BASE_URL` | `https://ck-sportcenter.lu` |
| `CK_POLL_INTERVAL_MS` | `60000` milliseconds |
| `DB_URL` | `jdbc:sqlite:./data/ckbot.db` |
| `TZ` | Process timezone; example uses `Europe/Luxembourg` |
| `SPRING_PROFILES_ACTIVE` | Optional `offline` or `postgres` profile |

Do not commit a real token. Missing live credentials cause startup to fail with a configuration message. Logs go to stdout and rotating files under `logs/`.

### PostgreSQL

Supply an existing PostgreSQL database and set these additional variables in `.env`:

```dotenv
SPRING_PROFILES_ACTIVE=postgres
DB_URL=jdbc:postgresql://localhost:5432/ckbot
DB_USER=ckbot
DB_PASSWORD=replace-with-your-private-password
```

For Docker, the JDBC hostname must be reachable from the application container; `localhost` refers to that container. The PostgreSQL profile selects the PostgreSQL driver/dialect rather than the default SQLite configuration. Back up an existing database before upgrades; the current application uses Hibernate schema update rather than versioned migrations. Move between database engines as a deliberate data migration.

## Repository structure

```text
.mvn/                  Maven Wrapper configuration
src/main/java/lu/ckbot/ Bot, parser, repositories, subscriptions and scheduled jobs
src/main/resources/    Runtime profiles and logging
src/test/              Notification, configuration and SQLite startup regressions
scripts/               Local launcher and disposable startup checks
Dockerfile             Source build and non-root Java runtime
```
