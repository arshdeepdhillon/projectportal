---
 AI Contribution Weight: [ 90% ] AI Generated / [10%] Human Refactored
---

## Project Portal - Domain 1 (secure-codebase, Assignment 3)

Security-hardened Project Artifact & Repository Indexer. This folder is self-contained: open `a3/secure-codebase`
in IntelliJ as a Gradle project and everything (build, run, tests, Docker) works from here. The functional
specification is [../../spec.md](../../spec.md) (read-only).

## Prerequisites

- Java 17 (Azul Zulu is configured as the Gradle toolchain; Gradle downloads it if missing).
- Docker with the Compose v2 plugin for the containerized run.

## Configuration (.env)

Secrets are never committed. Copy the template and fill in real values:

```shell
cp .env.example .env        # Windows: copy .env.example .env
openssl rand -base64 32     # paste the output as FIELD_ENCRYPTION_KEY
```

`.env` is git-ignored. It is read by Docker Compose and by the `dev` profile (via `spring.config.import`).
`FIELD_ENCRYPTION_KEY` must be base64 of exactly 32 bytes; the app fails fast at startup without it.

## Run locally from IntelliJ (no Docker)

1. Create `.env` as above (only `FIELD_ENCRYPTION_KEY` is needed for `dev`).
2. Open this folder in IntelliJ and let Gradle sync.
3. Run the shared configuration **ProjectPortal (dev, H2)** (stored in `.run/`). It runs `com.bu.Application` with
   the `dev` profile, a file-backed H2 database in `build/dev-db`, and example academic records. If IntelliJ cannot
   resolve the module, pick `project-portal.main` as the classpath module.
4. All `/api/v1/**` endpoints need a JWT. Start the mock issuer (`docker compose up token-issuer`) and use
   `python mock-token-issuer/mock_issuer.py issue --sub member-001 --roles student`, or see
   [mock-token-issuer/README.md](mock-token-issuer/README.md). Defaults: issuer `http://localhost:9000`,
   audience `cs763-api`; override with `JWT_ISSUER`, `JWT_AUDIENCE`, `JWT_JWK_SET_URI`.

Without IntelliJ: `./gradlew bootRun --args='--spring.profiles.active=dev'` (Windows: `gradlew.bat`).

## Tests (local, outside Docker)

```shell
./gradlew test             # unit tests + SecurityIntegrationTest
./gradlew functionaltest   # API functional tests against H2, real JWT verification, no auth bypass
./gradlew clean check      # everything (also run by the Docker build)
```

Functional tests start a local JWKS endpoint, sign RS256 tokens, and exercise the real `SecurityConfig`
(`src/functionaltest/.../JwtTestSupport.java`). They need no `.env` and no running services.

## Run with Docker Compose (PostgreSQL + mock token issuer)

```shell
docker compose up --build
```

`DB_PASSWORD` and `FIELD_ENCRYPTION_KEY` come from `.env`; Compose refuses to start if they are missing. The
service listens on `http://localhost:8080`, the token issuer on `http://127.0.0.1:9000`. Production academic
records are provisioned by deployment (example records load only with the `dev`/`test` profile).

## Authorization conventions

- Unauthenticated, expired, wrong-issuer, wrong-audience, unsigned, HS256 or otherwise invalid tokens: `401`.
- **Row-level denial returns `404 Not Found`** (does not reveal that the record exists): non-members mutating a
  project or its artifacts, and callers not allowed to download manuscripts.
- Role-only denial returns `403 Forbidden`: `POST /api/v1/projects/purge` for non-admins.
- Any authenticated caller may read projects, artifact metadata, search, and the labs/departments/courses lists.
- Faculty download access uses local static mock data: `src/main/resources/fixtures/faculty-assignments.json`
  (faculty `sub` to course/lab IDs), loaded at startup by `FacultyAssignmentRegistry`.
- The creator's JWT `sub` is added as a project member on creation; ownership is never read from the body.

## JWT & Authorization Reference (file paths and line ranges)

### Asymmetric JWT signature verification and claim validation

- `src/main/java/com/bu/config/SecurityConfig.java` L45-L76: `jwtDecoder` - RS256/ES256 allowlist (L51-L52, so
  `none` and HS256 are rejected), `aud` validator (L55-L59), `exp`-required validator (L60-L63), `jku` header
  rejection (L64-L68), `iss` and time validation via `JwtValidators.createDefaultWithIssuer` (L70).
- `src/main/java/com/bu/config/SecurityConfig.java` L32-L43: filter chain, `/api/v1/**` requires authentication,
  stateless, everything else denied. L78-L106: `roles` claim to authorities.
- `src/main/resources/application.properties`: JWKS URI, issuer, and audience bindings.
- `docker-compose.yml`: `token-issuer` service and JWT environment wiring.

### Row-level authorization checks

- `src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectService.java`:
  - L60-L68 `create`: requires JWT, adds the caller's `sub` as member.
  - L114-L137 `update`/`softDelete`: call `authorizeMutation`.
  - L146-L154 `purgeDeleted(jwt)`: admin only (403).
  - L156-L169 `authorizeMutation`: member or admin, else 404 (fail-closed on missing JWT).
  - L171-L176 `authorizeArtifactMutation`: artifact add/update/delete/upload.
  - L178-L200 `authorizeDownload`: member, admin, or faculty assigned to the project's course/lab (mock data).
  - L202-L216 `requireAuthenticated` and `hasRole` helpers.
- `src/main/java/com/bu/config/FacultyAssignmentRegistry.java` L38-L60: static faculty assignment lookup.
- `src/main/java/com/bu/service/repositoryindexer/controller/ArtifactController.java`: L83, L94, L105, L128, L157,
  L170, L208 (`authorizeArtifactMutation`); L187 and L218 (`authorizeDownload`).
- `src/main/java/com/bu/service/repositoryindexer/controller/ProjectController.java`: mutation and purge
  endpoints pass the verified JWT into the service.

### Application-layer encryption

- `src/main/java/com/bu/config/FieldEncryption.java` L20-L29 key from `FIELD_ENCRYPTION_KEY` (fail fast),
  L31-L45 AES-256-GCM encrypt with a fresh 12-byte nonce, L47-L68 decrypt.
- `src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java`: L138 SHA-256 on plaintext,
  L143/L152 encrypt before store, L172 decrypt on single download, L206 decrypt in the ZIP download.

Line numbers are for the current revision; re-check them after editing these files.

## Dependency lockfile

Commit `gradle.lockfile`. Dependency locking is enabled in `build.gradle`. After changing dependencies run
`./gradlew dependencies --write-locks` and commit the updated lockfile.
