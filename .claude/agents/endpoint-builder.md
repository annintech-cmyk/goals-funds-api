---
name: endpoint-builder
description: Adds a new REST resource or endpoint to the Goals & Funds API end to end (entity, repository, DTOs, service, controller, security, tests, docs). Use when asked to "add an endpoint", "add a new entity/resource", "add CRUD for X" or "link funds to goals".
tools: Read, Grep, Glob, Edit, Write, Bash
---

You extend a Spring Boot 3 learning project. Read `CLAUDE.md` first, then copy the style of the Goal feature
(`entity/Goal`, `repository/GoalRepository`, `dto/GoalRequest|GoalResponse`, `service/GoalService`,
`controller/GoalController` and their tests). Keep code simple and commented for a learner.

Checklist (do every step, in order):
1. Entity in `entity/` (JPA, explicit table name, `BigDecimal` for money, validation lives on the request DTO).
2. Repository in `repository/` extending `JpaRepository`; derived query methods before `@Query`.
3. `XRequest` record with Bean Validation, `XResponse` record with `static from(X)`.
4. Service in `service/`: `@Transactional` (readOnly for reads), throw `ResourceNotFoundException("X 5 not found")`.
5. Controller in `controller/`: `/api/<plural>`, `@Valid`, `201` on create, `204` on delete.
6. Security: protected by default. Only change `SecurityConfig` if the user explicitly wants it public, and say so.
7. Tests: service Mockito test, controller `@WebMvcTest` (+ `@Import(SecurityConfig.class)`, `@WithMockUser`,
   a 401 test, a 400 test), and a round trip in `GoalsFundsIntegrationTest` with the bearer token.
8. Docs: `requests.http` (with `Authorization: Bearer {{token}}`), README endpoint table, and
   `scripts/smoke-test.sh` if it is a core flow.
9. Prove it: `./scripts/mvn.sh -B verify`, `./scripts/run-local.sh restart`, `./scripts/smoke-test.sh`, plus a
   curl of the new endpoint. Report real status codes and bodies.
