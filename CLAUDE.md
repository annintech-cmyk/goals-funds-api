# Goals & Funds API: notes for Claude

A **learning project**: Spring Boot 3.5.16 REST microservice, Java 17 (source level), Maven, PostgreSQL via
Spring Data JPA, Spring Security with JWT, async events, an AI assistant (Spring AI 1.1.8 + local Ollama model + MCP server/client),
Docker, Kubernetes and a GitHub Actions CI/CD pipeline.
The owner is learning, so code must stay simple and **well commented**, and the README explains every feature.

## Folder tree

```
goals-funds-api/
├── CLAUDE.md                       this file
├── README.md                       user guide (sections 1-10); update it with every feature
├── pom.xml                         Java 17, Spring Boot 3.5.16, Spring AI BOM 1.1.8, JaCoCo (70% gate), Sonar
├── Dockerfile                      2 stages: maven:3.9-temurin-17 build, temurin:17-jre run as non-root "app"
├── docker-compose.yml              app + postgres:16 (sets JWT_SECRET)
├── requests.http                   sample calls; login saves {{token}}, every goals/funds call sends it
├── .github/workflows/ci-cd.yml     build/test -> SonarQube gate -> Docker build+smoke+Trivy -> GHCR push -> K8s deploy
├── .claude/
│   ├── settings.json               permissions + hooks
│   ├── hooks/compile-java.sh       PostToolUse: compiles after any .java edit
│   ├── hooks/verify-before-stop.sh Stop: mvn verify if code changed since last green run
│   ├── skills/goals-api-dev/       skill: run, smoke-test and extend the API locally
│   └── agents/                     subagents: test-writer, code-reviewer, endpoint-builder, devops-ci
├── scripts/
│   ├── mvn.sh                      finds Maven (PATH or IntelliJ's bundled copy)
│   ├── run-local.sh                start|stop|restart|status the app on :8080 with in-memory H2
│   └── smoke-test.sh               end-to-end checks against a running app (also used in CI)
├── sonar/docker-compose.sonar.yml  local SonarQube on :9000
├── k8s/                            00 namespace, 01 configmap+secret (DB + JWT_SECRET), 02 postgres,
│                                   03 app (2 replicas, probes), 04 seed Job + report CronJob (log in first)
└── src/
    ├── main/java/com/annintech/goalsfunds/
    │   ├── GoalsFundsApplication.java
    │   ├── config/AsyncConfig.java            @EnableAsync + thread pool "async-"
    │   ├── controller/                        Auth, Goal, Fund REST controllers (HTTP only, @Valid)
    │   ├── service/                           business rules, @Transactional, throw ResourceNotFoundException
    │   ├── repository/                        Spring Data JpaRepository interfaces
    │   ├── entity/                            User (table app_users), Goal, Fund
    │   ├── dto/                               Java records: *Request (validated) / *Response (static from())
    │   ├── exception/                         ResourceNotFoundException + GlobalExceptionHandler (JSON errors)
    │   ├── event/                             FundCreatedEvent + @Async @TransactionalEventListener
    │   ├── security/                          SecurityConfig (rules, HS256 encoder/decoder), TokenService
    │   └── ai/                                GoalsFundsTools (@Tool methods = MCP tools), McpServerConfig,
    │                                          GoalsMcpClient (lazy MCP client, service JWT), AssistantService
    │                                          (ChatClient + tools), RecordingToolCallback; endpoint in
    │                                          controller/AssistantController (POST /api/ai/ask)
    ├── main/resources/application.yml         env-overridable: DB_URL, DB_USERNAME, DB_PASSWORD, SERVER_PORT,
    │                                          JWT_SECRET (>=32 bytes), JWT_EXPIRY_MINUTES, OLLAMA_BASE_URL,
    │                                          OLLAMA_MODEL (qwen2.5:3b), MCP_SERVER_URL
    ├── main/resources/static/assistant.html   AI page: logs in, POSTs /api/ai/ask, shows answer + tools
    └── test/
        ├── java/.../service/*ServiceTest      Mockito unit tests (@ExtendWith(MockitoExtension))
        ├── java/.../controller/*ControllerTest @WebMvcTest + @Import(SecurityConfig) + @WithMockUser + @MockBean
        ├── java/.../security/                 TokenServiceTest (Mockito + ArgumentCaptor), JwtRoundTripTest (plain JUnit)
        ├── java/.../GoalsFundsIntegrationTest  @SpringBootTest + MockMvc + H2, logs in and uses a real JWT
        ├── java/.../ai/                       tools + AssistantService unit tests (ChatClient deep-stubbed),
        │                                      McpRoundTripIntegrationTest (RANDOM_PORT, real MCP client->server)
        └── resources/application.yml           H2 + test JWT secret + MCP settings (replaces the main yml)
```

## Commands

| Task | Command |
|---|---|
| Build + all tests + coverage gate | `./scripts/mvn.sh -B verify` |
| One test class | `./scripts/mvn.sh -q test -Dtest=GoalControllerTest` |
| Run locally (no Postgres/Docker) | `./scripts/run-local.sh start` (stop / restart / status) |
| End-to-end check of a running app | `./scripts/smoke-test.sh http://localhost:8080` |
| AI assistant (needs Ollama) | Ollama running + `qwen2.5:3b` pulled, then `./scripts/run-local.sh start`, open `/assistant.html` |
| Coverage report | `target/site/jacoco/index.html` after `verify` |
| Sonar against a local server | `./scripts/mvn.sh verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=...` |

## The owner's machine (macOS)

- **Ollama** (since 2026-12-04) is in `~/Applications/Ollama.app`; its CLI is
  `~/Applications/Ollama.app/Contents/Resources/ollama` (not on PATH). Start it with the app or `ollama serve`.
  Model `qwen2.5:3b` is pulled. Questions take ~1-3 s once the model is loaded.
- Only **OpenJDK 27** is installed. **No Docker, no PostgreSQL, no Homebrew, no `mvn` on PATH**.
  Maven comes from IntelliJ: `scripts/mvn.sh` finds it. Do not install system software without asking.
- Without Postgres, run with H2 in PostgreSQL mode (`scripts/run-local.sh` does this). H2 is a test-scope
  dependency, so the classpath is built with `-Dmdep.includeScope=test`.
- Git: public repo https://github.com/annintech-cmyk/goals-funds-api (since 2026-12-04), default branch `main`.
  Commits use the GitHub noreply email (set in this repo's local git config). Every push to `main` runs the CI
  pipeline; work on a branch and open a PR for anything non-trivial.
- VS Code's Java extension (running on this Mac) rewrites `target/classes` about a second after every save, even
  when the code doesn't compile, so Maven then says "Nothing to compile" and misses errors. The hooks therefore
  build into their own folder: `-Dbuild.dir=target/claude-compile` / `target/claude-verify` (the `build.dir`
  property in pom.xml). If a test fails with "Unresolved compilation problem", run `mvn clean verify`.

## Conventions

- Layers: Controller (HTTP, `@Valid`, status codes) -> Service (rules, `@Transactional`) -> Repository -> Entity.
  Controllers never touch repositories or entities; they speak DTO records.
- New endpoint = entity + repository + request/response records + service + controller + tests at all three
  levels (service Mockito, controller WebMvcTest, integration) + `requests.http` + README endpoint table +
  `scripts/smoke-test.sh` if it is a core flow. The `endpoint-builder` subagent follows this checklist.
- Errors: throw `ResourceNotFoundException` for 404; validation errors are handled centrally, returning
  `{"timestamp","status","error","fields"}`.
- Security: `/api/auth/**`, `/actuator/health/**`, `/actuator/info`, `/error`, `/assistant.html` are public; everything else needs
  `Authorization: Bearer <jwt>`. New public paths go in `SecurityConfig` deliberately, never by disabling security.
- Controller tests: `@WebMvcTest(X.class)` + `@Import(SecurityConfig.class)` + class-level `@WithMockUser`,
  and one `@WithAnonymousUser` test expecting 401.
- Comments explain *why* in plain English; this is a teaching codebase.
- Keep `docker-compose.yml`, `k8s/` and the CI workflow in step with any new env variable or auth change.

## Lessons learned (don't repeat these)

- **Java 27 vs Mockito**: Byte Buddy officially supports up to Java 23, so `@MockBean` of a class fails with
  "Java 27 (71) is not supported". Fixed in `pom.xml`: surefire `argLine` is
  `@{argLine} -Dnet.bytebuddy.experimental=true`. Keep `@{argLine}` first or JaCoCo loses its agent.
  Never pass `-DargLine=...` on the command line: it replaces JaCoCo's agent.
- `JwsHeader` lives in `org.springframework.security.oauth2.jwt`, not `...jose.jws`.
- `NimbusJwtEncoder` refuses `expiresAt` before `issuedAt`; to test expiry, sign claims with past dates directly.
  The decoder allows 60 seconds of clock skew.
- AssertJ `within(Duration)` doesn't exist for `Instant`; use `within(5, ChronoUnit.SECONDS)`.
- The k8s seed Job and CronJob call the API, so they must log in and send the token (the curl image has no
  jq: the token is pulled out with `sed`).
- A Kubernetes Job can't be re-applied with changes; the CI deploy stage applies only 00-03.
- Pin third-party GitHub Actions (e.g. Trivy) to a commit SHA; pass secrets to scripts via `env:`, never inline.
- **Spring AI vs Spring Boot**: Spring AI 1.1.x needs Boot 3.5; Spring AI 2.x needs Boot 4. That is why Boot
  went 3.3.5 -> 3.5.16.
- `src/test/resources/application.yml` REPLACES the main one, so MCP settings (`spring.ai.mcp.server.protocol:
  STATELESS`, `app.ai.mcp-server-url`) are repeated there; without them /mcp does not exist in tests.
- The MCP client connects to this same app, so it must connect lazily (first question), never at startup.
  It is built by hand (no spring-ai-starter-mcp-client): that starter's tool provider would also be picked up
  by the MCP server auto-config. A new @SpringBootTest(RANDOM_PORT) needs its own H2 db name.
- The sample `goalCrudRoundTrip` integration test assumes the first goal gets id 1; keep goal-creating tests
  in that class aware of this.
