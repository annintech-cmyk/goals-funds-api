# Goals & Funds API (Spring Boot learning project)

A small microservice built with **Java 17, Maven and Spring Boot 3**. It shows:

- A simple **user register/login** with just email and name (no password, learning only).
- **Spring Security + JWT**: login returns a signed token; goals and funds need `Authorization: Bearer <token>`.
- **Goals**: `id`, `goalName`, `goalAmount` with full CRUD.
- **Funds**: `fundId`, `fundGoalName`, `fundAmount` with full CRUD.
- Data saved in **PostgreSQL** through Spring Data JPA.
- An **asynchronous** example with `@Async` + Spring events.
- **Tests**: Mockito unit tests, MockMvc controller tests and an H2 integration test.
- An **AI assistant** (section 8): ask "which goal has the highest amount?" in plain English. A local LLM
  (**Ollama**) answers by calling the API's own **MCP tools**, built with **Spring AI**.
- **Docker**, **Docker Compose** and **Kubernetes** (including a Job and a CronJob).
- A **CI/CD pipeline** (GitHub Actions): tests + coverage, **SonarQube** quality gate, Docker image smoke test + vulnerability scan, push to GHCR, optional Kubernetes deploy.

### Demo

![Goals & Funds AI Assistant](demo/screenshots/05-create-goal.png)

Ask "which goal has the highest amount?" and a local LLM answers by calling the API's MCP tools.
See [all demo screenshots, step by step](demo/README.md) or watch the [46-second video](demo/goals-funds-ai-demo.mp4).

---

## 1. Project structure

```
goals-funds-api/
├── pom.xml                         Maven build: Java 17, dependencies
├── Dockerfile                      Builds the app image (2 stages)
├── docker-compose.yml              App + PostgreSQL on your machine
├── requests.http                   Ready-made requests for IntelliJ / VS Code
├── .github/workflows/ci-cd.yml     The CI/CD pipeline (section 9)
├── scripts/smoke-test.sh           End-to-end checks against a running app (used by CI)
├── scripts/run-local.sh            Start/stop the app with in-memory H2 (no Postgres or Docker needed)
├── scripts/mvn.sh                  Runs Maven from PATH or from IntelliJ's bundled copy
├── CLAUDE.md, .claude/             Claude Code setup: project notes, hooks, a skill and subagents
├── sonar/docker-compose.sonar.yml  A local SonarQube server
├── k8s/                            Kubernetes manifests (apply in number order)
└── src/
    ├── main/java/com/annintech/goalsfunds/
    │   ├── GoalsFundsApplication.java   main() entry point
    │   ├── controller/   HTTP layer: URLs, status codes, JSON in/out
    │   ├── service/      Business logic, transactions
    │   ├── repository/   Database access (Spring Data JPA interfaces)
    │   ├── entity/       JPA classes = database tables (User, Goal, Fund)
    │   ├── dto/          Request/response objects the API exposes
    │   ├── exception/    Not-found exception + global JSON error handler
    │   ├── event/        Async example: FundCreatedEvent + listener
    │   ├── config/       AsyncConfig: turns on @Async with a thread pool
    │   ├── ai/           AI assistant: MCP tools + server config, MCP client, AssistantService (section 8)
    │   └── security/     SecurityConfig (rules + JWT encoder/decoder) and TokenService
    ├── main/resources/application.yml   PostgreSQL, JWT, Ollama and MCP settings
    ├── main/resources/static/assistant.html   The AI assistant web page
    └── test/
        ├── java/.../service/      Mockito unit tests
        ├── java/.../controller/   MockMvc controller tests
        ├── java/.../GoalsFundsIntegrationTest.java  whole app + H2
        └── resources/application.yml   H2 settings used only by tests
```

### How a request flows

```
HTTP request
   │
   ▼
Controller  ──(DTO)──▶  Service  ──(Entity)──▶  Repository  ──SQL──▶  PostgreSQL
   ▲                       │
   └──── DTO response ─────┘
```

- **Controller** only deals with HTTP. It validates input with `@Valid` and calls the service.
- **Service** holds the rules (e.g. "throw 404 if the goal does not exist") and runs inside a transaction.
- **Repository** extends `JpaRepository`, so `save`, `findById`, `findAll` and `delete` come for free.
- **DTOs** (Java `record`s) keep the API shape separate from the database shape.

---

## 2. Endpoints

| Method | URL | What it does |
|---|---|---|
| POST | `/api/auth/register` | Register `{email, name}` (returns existing user if email already used) |
| POST | `/api/auth/login` | Login with `{email, name}`; returns a JWT `token`; 404 if no match |
| POST | `/api/goals` | Create a goal `{goalName, goalAmount}` |
| GET | `/api/goals` | List all goals |
| GET | `/api/goals/{id}` | Get one goal |
| PUT | `/api/goals/{id}` | Update a goal |
| DELETE | `/api/goals/{id}` | Delete a goal (204) |
| POST | `/api/funds` | Create a fund `{fundGoalName, fundAmount}` and trigger the async notification |
| GET | `/api/funds` | List all funds |
| GET | `/api/funds/{fundId}` | Get one fund |
| PUT | `/api/funds/{fundId}` | Update a fund |
| DELETE | `/api/funds/{fundId}` | Delete a fund (204) |
| POST | `/api/ai/ask` | Ask the AI assistant `{question}`; returns `{answer, toolsUsed}` (section 8) |
| POST | `/mcp` | The MCP server (JSON-RPC for MCP clients, not for people; needs a JWT too) |
| GET | `/assistant.html` | The AI assistant web page (public; it logs in by itself) |
| GET | `/actuator/health` | Health check (used by Docker/Kubernetes) |

Everything except `/api/auth/**` and `/actuator/health` needs a token (see section 2.1). Without one you get **401**.

Errors come back as JSON, for example:

```json
{"timestamp":"2026-12-04T00:48:55Z","status":404,"error":"Goal 1 not found"}
```

Invalid input (blank name, negative amount, bad email) returns **400** with a `fields` map.

### 2.1 Security (Spring Security + JWT)

How it works:

1. `POST /api/auth/login` checks the email + name, then `TokenService` creates a **JWT** signed with HMAC-SHA256.
   The token's `sub` is the email, it carries a `name` claim and expires after 60 minutes.
2. The client sends it on every other call: `Authorization: Bearer <token>`.
3. `SecurityConfig` sets up the filter chain as an **OAuth2 resource server**: Spring checks the signature and expiry
   on each request. No session or cookie is kept (stateless), so CSRF protection is turned off.

| Path | Access |
|---|---|
| `/api/auth/register`, `/api/auth/login` | Public |
| `/actuator/health/**`, `/actuator/info` | Public (Docker/Kubernetes probes) |
| `/assistant.html` | Public (just a page; it logs in and sends the JWT itself) |
| everything else (`/api/goals/**`, `/api/funds/**`, `/api/ai/**`, `/mcp`) | Valid JWT required, otherwise **401** |

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
        -d '{"email":"ann@example.com","name":"Ann"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
curl localhost:8080/api/goals -H "Authorization: Bearer $TOKEN"
```

Settings: `JWT_SECRET` (at least 32 characters; the default in `application.yml` is for your laptop only) and
`JWT_EXPIRY_MINUTES` (default 60). Learning-only shortcut: there is still no password, so anyone who knows an
email + name can log in. A real app would store a BCrypt password hash and check it in `UserService.login`.

---

## 3. Run locally

**Requirements:** Java 17+, Maven 3.9+, and PostgreSQL (or Docker for the database only).

1. Start PostgreSQL. The easiest way is Docker:
   ```bash
   docker run --name goals-db -e POSTGRES_DB=goalsdb -e POSTGRES_PASSWORD=postgres -p 5432:5432 -d postgres:16
   ```
   With a locally installed PostgreSQL instead, create the database: `CREATE DATABASE goalsdb;`
2. Run the app:
   ```bash
   mvn spring-boot:run
   ```
3. Try it:
   ```bash
   curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
        -d '{"email":"ann@example.com","name":"Ann"}'
   TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
        -d '{"email":"ann@example.com","name":"Ann"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
   curl -X POST localhost:8080/api/goals -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
        -d '{"goalName":"Laptop","goalAmount":1500}'
   curl localhost:8080/api/goals -H "Authorization: Bearer $TOKEN"
   ```
   Or open `requests.http` in IntelliJ / VS Code.

Tables (`app_users`, `goals`, `funds`) are created automatically (`ddl-auto: update`).

Settings can be changed with environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `JWT_SECRET`, `JWT_EXPIRY_MINUTES`.

---

## 4. Run the tests

```bash
mvn test
```

No PostgreSQL is needed: tests use the in-memory **H2** database from `src/test/resources/application.yml`.

| Test type | Files | What it shows |
|---|---|---|
| Unit (Mockito) | `service/*ServiceTest` | Service logic with a fake repository, no Spring, very fast |
| Controller (MockMvc) | `controller/*ControllerTest` | URLs, JSON, status codes, validation, 401 without a token; service is a `@MockBean`, user faked with `@WithMockUser` |
| Security (JUnit + Mockito) | `security/TokenServiceTest`, `security/JwtRoundTripTest` | Claims put in the JWT (encoder mocked, `ArgumentCaptor`); real sign/verify, tampered, foreign and expired tokens rejected |
| Integration | `GoalsFundsIntegrationTest` | Whole app + H2 database: logs in, uses the real JWT for a CRUD round trip, checks 401s |

Current result: **39 tests, 0 failures**.

`mvn verify` also writes a coverage report to `target/site/jacoco/index.html` and fails if line coverage drops below **70%** (currently about 90%).

---

## 5. The asynchronous example

When a fund is created:

1. `FundService.create()` saves the fund and publishes a `FundCreatedEvent`.
2. The HTTP response returns **immediately** (201 Created).
3. `FundNotificationListener.onFundCreated()` is marked `@Async` + `@TransactionalEventListener`,
   so it runs **after the database commit**, on a background thread named `async-1`, `async-2`...
   It simulates a slow task (2 seconds), like sending an email.
4. `AsyncConfig` has `@EnableAsync` and defines that thread pool.

In the logs you will see:

```
[async-1] Sending notification for fund 1 ...
[async-1] Notification sent: 250 added to goal 'Laptop'
```

In a real system the listener would publish to Kafka/RabbitMQ or call another service.

---

## 6. Run with Docker Compose

```bash
docker compose up --build
```

This builds the app image (see `Dockerfile`), starts PostgreSQL, waits until it is healthy, then starts the app on <http://localhost:8080>.
Stop with `Ctrl+C`, and `docker compose down -v` to delete the data as well.

---

## 7. Run on Kubernetes

The `k8s/` folder is a learning example for a local cluster such as **minikube**, **kind** or **Docker Desktop Kubernetes**.

| File | What it creates |
|---|---|
| `00-namespace.yaml` | Namespace `goals-funds` |
| `01-configmap-secret.yaml` | ConfigMap (DB URL) and Secret (DB user/password) |
| `02-postgres.yaml` | PostgreSQL: PersistentVolumeClaim, Deployment, Service `postgres` |
| `03-app.yaml` | The API: Deployment (2 replicas, health probes) and NodePort Service on port 30080 |
| `04-async-jobs.yaml` | **Async work in Kubernetes**: a one-off `Job` that seeds data, and a `CronJob` that calls the API every 5 minutes |

Steps:

```bash
# 1. Build the image so the cluster can see it
docker build -t goals-funds-api:1.0 .
minikube image load goals-funds-api:1.0      # minikube
# kind load docker-image goals-funds-api:1.0 # kind
# (Docker Desktop: nothing to do)

# 2. Deploy everything (files are applied in name order)
kubectl apply -f k8s/

# 3. Watch it start
kubectl get pods -n goals-funds -w

# 4. Call the API
kubectl port-forward -n goals-funds svc/goals-funds-api 8080:8080
curl localhost:8080/api/goals   # 401: log in first, see section 2.1

# 5. See the async Job / CronJob output
kubectl get jobs,cronjobs -n goals-funds
kubectl logs -n goals-funds job/seed-sample-data
kubectl logs -n goals-funds -l app=goals-funds-api | grep Notification

# Clean up
kubectl delete namespace goals-funds
```

**Why the Job and CronJob are "asynchronous":** they run in their own pods, separate from the API, and call it over HTTP through the Service (logging in first to get a JWT). The API never waits for them. A `Job` runs once until it succeeds (with retries); a `CronJob` creates a new Job on a schedule.

---

## 8. AI assistant (Ollama + Spring AI + MCP)

Ask questions in plain English and a **local** language model answers from your real data:

```
You: Which goal has the highest amount?
AI:  The goal with the highest amount is "Trip to Japan" with a target amount of $4200.00.
     (MCP tools called: getHighestGoal)
```

### The pieces

| Piece | What it is | Where |
|---|---|---|
| **LLM** | A model that reads text and writes the next words. It knows language, not your data. | `qwen2.5:3b` (1.9 GB) |
| **Ollama** | A program that downloads and runs LLMs on your own computer, behind an HTTP API on port 11434. | installed app |
| **Spring AI** | Spring's library for LLMs: `ChatClient` sends prompts to a model and runs the tool-calling loop. | `pom.xml` |
| **MCP tool** | A function the model may ask to run: name + description + JSON schema of its inputs. | `ai/GoalsFundsTools.java` |
| **MCP server** | Publishes tools over the Model Context Protocol, at `POST /mcp` (JSON-RPC: `tools/list`, `tools/call`). | `ai/McpServerConfig.java` |
| **MCP client** | Connects to an MCP server, lists its tools and calls them for the model. | `ai/GoalsMcpClient.java` |

Tools offered: `listGoals`, `getHighestGoal`, `createGoal`, `listFunds`, `getHighestFund`, `createFund`.
"Highest paid" means "largest amount". The tools just call `GoalService` / `FundService`, so the rules stay in one place.

### What happens when you press Ask

```
Browser ──POST /api/ai/ask + JWT──▶ AssistantController ──▶ AssistantService (ChatClient)
                                                               │ 1. question + tool list
                                                               ▼
                                                        Ollama (qwen2.5:3b)
                                                               │ 2. "call getHighestGoal {}"
                                                               ▼
     GoalsMcpClient ──POST /mcp tools/call + service JWT──▶ MCP server ──▶ GoalService ──▶ DB
                                                               │ 3. {"goalName":"Trip to Japan",...}
                                                               ▼
                                                        Ollama writes the answer  ──▶ back to the browser
```

The model never touches the database: it can only *ask* for a tool, and our code runs it.

**Security.** `/api/ai/ask` and `/mcp` both need a JWT. The MCP client signs its own short-lived *service token*
(subject `ai-assistant@goals-funds-api`) with `TokenService` for every request. Only a logged-in user can reach
the assistant, so this opens no new door.

**Why one app is both server and client.** It keeps the demo to one process. The MCP client connects lazily
(on the first question), because at startup our web server is not listening yet. Point `MCP_SERVER_URL` at
another service and nothing else changes. Any other MCP client (Claude Desktop, an IDE) could use `/mcp` too.

### Run it

```bash
# 1. Ollama (one time): install the app from ollama.com, then download the model (1.9 GB)
ollama pull qwen2.5:3b          # Ollama must be running: open the Ollama app, or run "ollama serve"
# 2. Start the API
./scripts/run-local.sh start
# 3. Open the page
open http://localhost:8080/assistant.html
```

Or with curl (after logging in as in section 2.1):

```bash
curl -s -X POST localhost:8080/api/ai/ask -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -d '{"question":"Which fund is the highest paid?"}'
# {"answer":"The highest paid fund is for the \"Emergency fund\" goal with an amount of $1200.00.",
#  "toolsUsed":["getHighestFund"]}
```

| Setting | Default | Meaning |
|---|---|---|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Where Ollama runs |
| `OLLAMA_MODEL` | `qwen2.5:3b` | Any Ollama model that supports tools (e.g. `llama3.2:3b`) |
| `MCP_SERVER_URL` | this app itself | Where the MCP client finds the MCP server |

If Ollama is not running, `/api/ai/ask` returns **503** with a clear message; everything else keeps working.

**Tests** need no Ollama: `AssistantServiceTest` mocks the model, `AssistantControllerTest` checks the HTTP side, and
`McpRoundTripIntegrationTest` starts the app on a real port and makes the real MCP client call the real MCP server.

**Industry note.** Real teams keep the model call behind their own endpoint like this (never the browser talking
to the model), give tools narrow, well described jobs, log every tool call, and are careful with tools that
*change* data (often they ask the user to confirm). Larger hosted models (Claude, GPT) are far more reliable
than a 3B local model; the local one is free, private and good enough for simple questions.

---

## 9. CI/CD pipeline (GitHub Actions)

File: `.github/workflows/ci-cd.yml`. It runs on every pull request and every push to `main` (and by hand from the Actions tab).

```
 build & test ──▶ SonarQube ──▶ Docker build ──▶ smoke test ──▶ Trivy scan ──▶ push to GHCR ──▶ deploy to K8s
 (mvn verify,      (Quality      (Dockerfile)    (image + real    (CRITICAL      (main only)      (main only,
  coverage ≥70%)    Gate)                          PostgreSQL)       CVEs fail)                      optional)
```

| Stage | What happens | Fails the pipeline when |
|---|---|---|
| **Build & test** | `mvn verify`: compile, all tests, JaCoCo coverage. Test and coverage reports are saved as a downloadable artifact. | a test fails or line coverage < 70% |
| **SonarQube** | Sends code + coverage to SonarQube/SonarCloud and **waits for the Quality Gate** (bugs, vulnerabilities, code smells, duplication, coverage on new code). | the Quality Gate is red |
| **Docker** | Builds the image, starts it next to a real PostgreSQL 16, runs `scripts/smoke-test.sh` (register, login, CRUD with the JWT, 401 checks), then scans it with **Trivy**. Only after all that passes, pushes it to `ghcr.io/<owner>/<repo>` with tags `sha-xxxxxxx` and `latest`. | the image doesn't start, a smoke check fails, or a fixable CRITICAL vulnerability is found |
| **Deploy** | `kubectl apply` of the manifests, then `kubectl set image` to the new `sha-` tag and waits for the rollout. | the rollout doesn't finish in 3 minutes |

Pull requests run build, SonarQube and the Docker test, but **never push or deploy**.

### Setup (one time)

1. Put the project on GitHub and push to `main`. The first run starts by itself.
2. **SonarQube**, pick one:
   - **SonarCloud** (free for public repos): sign in at <https://sonarcloud.io> with GitHub, import the repo, and turn off "Automatic Analysis" (the pipeline does it).
   - **Your own SonarQube**: any server reachable from GitHub. For trying it on your laptop, `docker compose -f sonar/docker-compose.sonar.yml up -d` then <http://localhost:9000> (GitHub's runners cannot reach your laptop, so this one is for local runs only).
3. In the GitHub repo, **Settings → Secrets and variables → Actions**, add:

| Name | Kind | Needed for | Value |
|---|---|---|---|
| `SONAR_TOKEN` | Secret | SonarQube | Token from SonarCloud/SonarQube (My Account → Security). Without it the Sonar stage is skipped with a warning. |
| `SONAR_HOST_URL` | Secret | SonarQube | Only for your own server, e.g. `https://sonar.example.com`. Leave out for SonarCloud. |
| `SONAR_ORGANIZATION` | Variable | SonarCloud | Your SonarCloud organization key. |
| `SONAR_PROJECT_KEY` | Variable | SonarCloud | The project key SonarCloud shows (usually `<org>_<repo>`). Defaults to `goals-funds-api`. |
| `DEPLOY_TO_K8S` | Variable | Deploy | `true` to turn the deploy stage on. |
| `KUBE_CONFIG` | Secret | Deploy | Your kubeconfig, base64-encoded: `base64 -i ~/.kube/config` |

Pushing the image needs no secret: the built-in `GITHUB_TOKEN` can write to GHCR. If the package is private, the cluster
needs a pull secret (`kubectl create secret docker-registry ...`), or make the package public in GitHub → Packages.
The deploy stage runs in a GitHub **environment** called `dev`; add required reviewers to it for a manual approval step.

### Run the same checks locally

```bash
mvn verify                                        # tests + coverage gate
mvn verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
docker build -t goals-funds-api:test .
./scripts/smoke-test.sh http://localhost:8080     # against any running copy of the app
```

---

## 10. Ideas to extend it

- Link funds to goals with `@ManyToOne` and show "amount saved vs goal amount".
- Add a BCrypt password to users, and roles (`ROLE_ADMIN`) checked with `@PreAuthorize`.
- Make goals and funds belong to the logged-in user (read the email from the JWT).
- Replace `ddl-auto: update` with Flyway migrations.
- Add Swagger UI with `springdoc-openapi`.
- Send the async event to Kafka instead of logging it.
- AI: add a `getGoalProgress` tool (funds saved vs goal amount), stream the answer word by word, or let
  Claude Desktop use the `/mcp` server directly.

---

© 2026 AnnInTech. All rights reserved.
