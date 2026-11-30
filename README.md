# Website Monitor

[![CI](https://github.com/shmerwin/Website-Monitor/actions/workflows/ci.yml/badge.svg)](https://github.com/shmerwin/Website-Monitor/actions/workflows/ci.yml)
![Java 25](https://img.shields.io/badge/Java-25-blue)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6db33f)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A self-hosted web app that watches web pages and tells you **what** changed: exam results,
a course page, a release list, a product page. Add a URL, pick how often to check it, and get an
e-mail or Discord message with a diff when it changes.

![Dashboard](docs/screenshots/dashboard.png)

## Features

- **Watch any public web page** with its own check interval (1 minute to 7 days).
- **Three comparison modes**
  - `TEXT`: only the visible text counts. Scripts, styles and markup changes are ignored, so rotating tokens don't cause false alarms.
  - `HTML`: any change in the page source.
  - `SIZE`: only reacts when the length of the page changes.
- **Change history with diffs**: every change is stored with a line-based diff (`+` added, `-` removed).
- **Notifications** by e-mail (SMTP) and/or webhook (Discord or plain JSON for your own scripts).
- **Web UI and REST API**, both validated, with RFC 9457 problem details for API errors.
- **Runs anywhere**: zero-setup in-memory H2 for trying it out, PostgreSQL via Docker Compose, or Kubernetes with the included Kustomize manifests.

<details>
<summary>Detail page with change history and diff</summary>

![Change history with diff](docs/screenshots/change-detail.png)
</details>

## Quickstart

### With Docker (app + PostgreSQL)

```bash
git clone https://github.com/shmerwin/Website-Monitor.git
cd Website-Monitor
docker compose up --build
```

Open <http://localhost:8080>. Data is kept in a Docker volume.

To turn on notifications, copy `.env.example` to `.env`, fill in the values you need and restart.
`.env` is git-ignored, so your credentials stay local.

### Without Docker (Java 25)

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

This uses an in-memory H2 database: nothing to install, but data is lost on restart.
To use your own PostgreSQL instead:

```bash
SPRING_PROFILES_ACTIVE=postgres DB_HOST=localhost DB_NAME=website_monitor \
DB_USER=monitor DB_PASSWORD=secret ./mvnw spring-boot:run
```

### Run the tests

```bash
./mvnw verify
```

The PostgreSQL test uses Testcontainers and is skipped automatically if Docker is not running.

## Deploying to Kubernetes

Kustomize manifests live in [`deploy/`](deploy): a `base` with the app Deployment, its Service, a ConfigMap
and PostgreSQL as a StatefulSet with a PersistentVolumeClaim, plus an overlay `overlays/local` for
kind or minikube. CI deploys exactly this overlay to a kind cluster on every pull request.

What the manifests take care of:

- **Probes**: startup and liveness on `/actuator/health/liveness`, readiness on `/actuator/health/readiness`.
  Readiness includes the database, liveness does not, so a database outage takes the pods out of the
  Service instead of restarting them in a loop.
- **Security**: non-root (UID 10001 for the app, 70 for PostgreSQL), `allowPrivilegeEscalation: false`,
  all capabilities dropped, `seccompProfile: RuntimeDefault`, read-only root filesystem
  (with `emptyDir` volumes where a writable directory is needed), no service account token.
- **Resources**: requests and limits for both containers.
- **Two app replicas** without double checks: ShedLock and Flyway's migration lock (see [Design decisions](#design-decisions)).
- **No secrets in the repository**: the database password and the optional notification settings are
  Secrets you create yourself; [`deploy/secret.example.yaml`](deploy/secret.example.yaml) is only a template.

### Local cluster with kind

```bash
kind create cluster --name website-monitor

docker build -t website-monitor:local .
kind load docker-image website-monitor:local --name website-monitor

kubectl create namespace website-monitor
kubectl -n website-monitor create secret generic website-monitor-db \
  --from-literal=password="$(openssl rand -hex 16)"
kubectl apply -k deploy/overlays/local

kubectl -n website-monitor rollout status deployment/website-monitor
kubectl -n website-monitor port-forward service/website-monitor 8080:8080
```

Then open <http://localhost:8080>.

### minikube

Same as above, but load the image with `minikube image load website-monitor:local` instead of
`kind load`. With `minikube addons enable ingress` the included Ingress serves the app at
<http://website-monitor.localtest.me> (`minikube tunnel` may be needed, depending on the driver).

### Notifications

```bash
kubectl -n website-monitor create secret generic website-monitor-notifications \
  --from-literal=MONITOR_NOTIFICATIONS_WEBHOOK_URL='https://discord.com/api/webhooks/...' \
  --from-literal=MONITOR_NOTIFICATIONS_WEBHOOK_FORMAT=DISCORD
kubectl -n website-monitor rollout restart deployment/website-monitor
```

### Other clusters

The base references the image `ghcr.io/shmerwin/website-monitor:latest`, which CI publishes on every
push to `main`. Point an overlay at your own registry with `kustomize edit set image` if needed, and
set `MONITOR_NOTIFICATIONS_APP_URL` in the ConfigMap to the public URL of your Ingress.

## Configuration

Everything is configured with environment variables. Nothing secret lives in the repository.

| Variable | Default | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | – | `postgres` to use PostgreSQL instead of in-memory H2 |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | `localhost`, `5432`, `website_monitor`, `monitor`, – | PostgreSQL connection (`postgres` profile) |
| `MONITOR_NOTIFICATIONS_APP_URL` | `http://localhost:8080` | Base URL for links in notifications |
| `MONITOR_NOTIFICATIONS_EMAIL_TO` | – | Recipient; e-mail is **on** when set |
| `MONITOR_NOTIFICATIONS_EMAIL_FROM` | `website-monitor@localhost` | Sender address |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | – | SMTP server (standard Spring Boot settings) |
| `MONITOR_NOTIFICATIONS_WEBHOOK_URL` | – | Webhook URL; webhooks are **on** when set |
| `MONITOR_NOTIFICATIONS_WEBHOOK_FORMAT` | `GENERIC` | `DISCORD` or `GENERIC` |
| `MONITOR_SCHEDULER_POLL_INTERVAL` | `PT30S` | How often the scheduler looks for due checks |

## REST API

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/subscriptions` | List all watched pages |
| `POST` | `/api/subscriptions` | Watch a new page (`201 Created`) |
| `GET` | `/api/subscriptions/{id}` | Get one |
| `PUT` | `/api/subscriptions/{id}` | Update name, URL, interval or mode |
| `DELETE` | `/api/subscriptions/{id}` | Stop watching and delete the history (`204`) |
| `GET` | `/api/subscriptions/{id}/changes` | Change history with diffs, newest first |
| `POST` | `/api/subscriptions/{id}/check` | Check right now |

```bash
curl -X POST http://localhost:8080/api/subscriptions \
  -H 'Content-Type: application/json' \
  -d '{"name": "Exam results", "url": "https://example.com/exams", "checkIntervalMinutes": 15, "comparisonMode": "TEXT"}'
```

Invalid input returns `400` with the failing fields:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid request content.",
  "errors": { "url": "must start with http:// or https://" }
}
```

## Architecture

```mermaid
flowchart LR
    subgraph web["web"]
        UI["SubscriptionPageController<br/>(Thymeleaf UI)"]
        API["SubscriptionApiController<br/>(REST API)"]
    end
    subgraph monitoring["monitoring"]
        SCH["CheckScheduler<br/>@Scheduled, every 30 s"]
        MON["MonitorService"]
        FET["HttpPageFetcher"]
    end
    subgraph comparison["comparison"]
        STR["ComparisonStrategy<br/>TEXT / HTML / SIZE"]
        DIFF["ChangeDiff + PageText<br/>(java-diff-utils, jsoup)"]
    end
    subgraph notification["notification"]
        LOG["LoggingNotifier"]
        MAIL["EmailNotifier"]
        HOOK["WebhookNotifier"]
    end
    subgraph subscription["subscription"]
        SVC["SubscriptionService"]
        REPO[("Subscription / ChangeEvent<br/>JPA + Flyway<br/>H2 or PostgreSQL")]
    end

    UI --> SVC
    API --> SVC
    UI -- "check now" --> MON
    API -- "check now" --> MON
    SCH -- "due ids" --> REPO
    SCH --> MON
    MON --> FET
    FET -- "HTTP GET" --> WEB(("Website"))
    MON --> STR
    MON --> DIFF
    MON --> REPO
    SVC --> REPO
    MON -. "ChangeListener.onChange()" .-> LOG
    MON -. "ChangeListener.onChange()" .-> MAIL
    MON -. "ChangeListener.onChange()" .-> HOOK
```

**What happens during a check** (`MonitorService#check`):

1. `CheckScheduler` asks the database for subscriptions whose `next_check_at` has passed.
2. `HttpPageFetcher` downloads the page (timeouts, redirects; non-2xx counts as an error).
3. The subscription's `ComparisonStrategy` compares it with the stored version.
4. On a change, `ChangeDiff` builds a diff of the visible text, and the new version plus a `ChangeEvent` are saved in one transaction.
5. Every registered `ChangeListener` is notified: log, e-mail, webhook.

### Design decisions

- **Strategy pattern for comparisons.** `ComparisonMode` (stored in the DB) maps to a `ComparisonStrategy`. A new mode is one new class and one enum constant.
- **Observer pattern for notifications.** `MonitorService` only knows the `ChangeListener` interface. Spring injects every listener bean, so adding a channel needs no change to the monitoring code. A failing channel is logged and does not stop the others.
- **One polling job instead of one timer per page.** The schedule lives in the database (`next_check_at`, indexed). It survives restarts, picks up new or edited pages without extra code, and the poller only loads ids, not page content.
- **No HTTP call inside a DB transaction.** A slow website must not hold a database connection. The page is fetched first, then the results are written in one short transaction.
- **Optimistic locking** (`@Version`) so a running check cannot silently overwrite an edit made at the same time.
- **A failed download is not a change.** It is recorded as `lastError` and the old content stays the baseline.
- **Schema owned by Flyway**, Hibernate only validates it. The same migrations run on H2 and PostgreSQL, and CI tests both.
- **Secrets only via environment.** Notification channels turn themselves on when their variable is set; blank values from Docker Compose count as unset.
- **Safe to run several instances.** The scheduled job is guarded by [ShedLock](https://github.com/lukas-krecan/ShedLock): a lock row in the `shedlock` table (using the database clock) lets only one instance run the checks at a time, so a page is never checked twice. Flyway takes a PostgreSQL advisory lock while migrating, so pods starting at the same time apply each migration exactly once.

### Project structure

```
deploy/
├── base/           Kubernetes manifests (Deployment, Service, PostgreSQL StatefulSet, ConfigMap)
├── overlays/local/ kind / minikube overlay (namespace, local image, Ingress)
└── secret.example.yaml
src/main/java/de/monitor
├── comparison/     strategies, PageText (HTML -> text lines), ChangeDiff
├── monitoring/     MonitorService, CheckScheduler, PageFetcher, ChangeListener
├── notification/   LoggingNotifier, EmailNotifier, WebhookNotifier, configuration
├── subscription/   JPA entities, repositories, SubscriptionService
└── web/            REST controller, Thymeleaf controller, DTOs, error handling
src/main/resources
├── db/migration/   Flyway SQL migrations
├── templates/      Thymeleaf views
└── static/css/     stylesheet (no framework, no CDN)
```

## Testing

| Level | Examples | Tools |
|---|---|---|
| Unit | strategies, text extraction, diffs, scheduling rules, notifier payloads | JUnit 5, AssertJ, Mockito |
| Persistence | migrations, large page content, cascade delete, due-check query | `@DataJpaTest` on H2, **PostgreSQL via Testcontainers** |
| HTTP | page fetching, webhook requests, a "website" that changes between checks | **WireMock** |
| Web | REST API incl. validation and error responses, UI forms | `@SpringBootTest` + MockMvc |
| Deployment | Docker image + Compose stack against PostgreSQL; Kustomize manifests validated with kubeconform and deployed to a kind cluster | GitHub Actions |

## Limitations

- **No login.** It is meant for one person on a local machine or a private network. Don't expose it to the internet as it is: anyone with access could make the server request arbitrary URLs.
- Pages that render their content with JavaScript are compared by their initial HTML only.
- Checks run one after another. That is fine for dozens of pages, not thousands.

Possible next steps: user accounts with Spring Security, CSS selectors to watch only part of a page, and retries with backoff for failing pages.

## License

[MIT](LICENSE)
