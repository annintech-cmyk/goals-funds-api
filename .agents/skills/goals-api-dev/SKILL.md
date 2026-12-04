---
name: goals-api-dev
description: Run, test, smoke-check and extend the Goals & Funds Spring Boot API in this folder. Use when asked to "run the app", "start the API", "test the goals endpoints", "check it works", "add an endpoint/resource", "run the pipeline checks locally", or after any code change that should be proven end to end. Works on a Mac with no Docker or PostgreSQL (uses H2) and finds Maven automatically.
---

# Goals & Funds API: dev loop

Read `AGENTS.md` first: it has the folder tree, conventions and the machine's quirks (Java 27, no Docker/Postgres,
Maven from IntelliJ via `scripts/mvn.sh`).

## 1. Run it

```bash
./scripts/run-local.sh start      # compiles, starts on :8080 with in-memory H2, waits for /actuator/health
./scripts/run-local.sh restart    # after code changes (the running JVM does not reload classes)
./scripts/run-local.sh stop
```

Log: `target/app.log`. If port 8080 is busy, `./scripts/run-local.sh stop` first.

## 2. Prove it works

```bash
./scripts/smoke-test.sh http://localhost:8080
```

11 checks: health public, 401 without token, register, login (JWT), goal create/list/update/delete, fund create,
404 after delete, fake token rejected. For a manual call:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"ann@example.com","name":"Ann"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
curl -s localhost:8080/api/goals -H "Authorization: Bearer $TOKEN"
```

(Register the user first if the app was just restarted: data lives in memory.)

## 3. Run what CI runs

```bash
./scripts/mvn.sh -B verify        # all tests + JaCoCo 70% line-coverage gate (CI stage 1)
```

SonarQube, the Docker build and Trivy need Docker, which this Mac doesn't have; say so instead of skipping silently.

## 4. Extending the API

For a new resource or endpoint, use the `endpoint-builder` subagent, or follow its checklist yourself:
entity -> repository -> request/response records -> service -> controller -> tests (service Mockito, controller
WebMvcTest with `@Import(SecurityConfig.class)` + `@WithMockUser` + one 401 test, integration with a real JWT) ->
`requests.http` -> README endpoint table -> `scripts/smoke-test.sh` if it is a core flow.
Then `verify`, `run-local.sh restart`, `smoke-test.sh`, and report the real HTTP results.

## 5. Report

Show the user the actual status codes and bodies you got, the test count, and coverage from
`target/site/jacoco/jacoco.xml`. Never claim a stage passed that you could not run.
