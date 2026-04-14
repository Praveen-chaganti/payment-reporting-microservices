# Payments Reporting Platform v6

This version extends the earlier microservice scaffold with advanced banking-platform features requested after the architecture review.

## New in v6
- ISO 20022 XSD validation hooks plus business-rule validation
- DLQ UI scaffold with replay diff viewer
- Drools and JSON rule engines for enrichment
- Multi-tenant support for bank/client separation
- Approval workflow before replay commit
- Streaming ISO parser support retained from the prior version
- Parser versioning and replay audit retained from prior versions

## Services
- api-gateway
- auth-service
- intake-service
- parser-service
- report-service
- replay-service
- ui

## Bank-grade design notes
- XSD resources are included as stubs to show where certified schemas belong.
- The rule packs are config-driven under `parser-service/src/main/resources/rules`.
- Replay requests now require an approval step before publishing to the replay topic.
- Tenant separation is modeled with tenant entities and tenant-aware context support.

## Key paths
- `parser-service/.../Iso20022StreamingValidatorParser.java`
- `parser-service/.../IsoXsdValidator.java`
- `parser-service/.../IsoBusinessRuleValidator.java`
- `parser-service/.../DroolsEnrichmentService.java`
- `parser-service/.../JsonRuleEnrichmentService.java`
- `replay-service/.../ReplayApprovalService.java`
- `ui/src/App.tsx`

## Honest note
This is a stronger architecture and code scaffold, but real bank certification still requires institution-specific XSDs, implementation guides, test packs, and certification evidence.


## v7 parser-service hardening
- fixed broken parser-service Java sources in the previous package
- parser-service now includes:
  - Kafka consumers for `files.received` and `payments.replay`
  - DLQ publish path to `payments.parser.dlq`
  - S3/MinIO raw-file fetch in parser-service
  - parser replay API and replay audit persistence
  - JWT filter in parser-service
  - corrected NACHA and BAI2 parser sources
  - ISO 20022 adapter wired into the parser selection path

Note: this is now a far more complete end-to-end parser-service scaffold, but still not institution-certified without bank/network-specific rule packs and certification files.


## v8 note
- Parser service was rewritten to be end-to-end complete and internally consistent.
- Maven is not installed in this execution environment, so I could not run a full reactor build here. The source tree was cleaned up for compileability and packaged as a corrected scaffold.


## Dockerized local run

Build and start all infrastructure and services with:

```bash
docker compose up --build
```

Public ports:
- api-gateway: 8080
- auth-service: 8081
- intake-service: 8082
- parser-service: 8083
- report-service: 8084
- replay-service: 8086
- MinIO API: 9000
- MinIO Console: 9001
- Kafka host port: 9092

Notes:
- inside Docker, services talk to each other using service names like `parser-service`, `kafka`, and `minio`
- the parser raw payload escaping bug was fixed by replacing manual JSON string building with Jackson serialization helpers
- the shared `FileReceivedEvent` contract is now used consistently with `fileId`, `objectKey`, `checksum`, `declaredType`, and `receivedAt`


## Docker build fix
This package updates module POMs so each service and shared-lib builds independently inside Docker without inheriting the root aggregator POM.


Docker note: v11 standardizes all services to a single `postgres` Docker hostname and creates separate databases via `docker/postgres-init/01-create-databases.sql`. This avoids `UnknownHostException` errors like `postgres-report` and waits for Postgres health before starting services.


v12 fix: downgraded Docker Postgres image from 16 to 15 because the current Flyway/Spring Boot combination in this project rejected PostgreSQL 16.13 with `Unsupported Database: PostgreSQL 16.13` during startup.


v13 fix: added `org.flywaydb:flyway-database-postgresql` to services using Flyway. Flyway 10 modularized database support, and PostgreSQL support must be included as a separate dependency in Java projects. See Redgate Flyway PostgreSQL docs.


v15 extra fixes:
- parser-service/report-service/api-gateway/replay-service/auth-service now include JJWT runtime dependencies (`jjwt-impl`, `jjwt-jackson`) so `JwtService` can initialize at runtime.
- auth-service `DataSeeder` changed from fragile `@PostConstruct` + EntityManager merge calls to an idempotent `CommandLineRunner` using repositories.
- added `AppRoleRepository` and idempotent entitlement seeding.
- all service Dockerfiles standardized to the requested two-stage `shared-lib` + service build pattern.


v16 auth-service fixes:
- added missing `existsByUserIdAndAccountNumber` repository method.
- cleaned duplicate JJWT dependencies in auth-service.
- added `TenantMembershipRepository` and tenant membership seeding/lookup.
- added bean-based `JwtService` config for auth-service.
- tightened security: `/auth/login` public, `/auth/me` authenticated, `/auth/admin/**` requires ADMIN.
- added JWT auth filter for auth-service protected endpoints.
- added admin endpoints for user creation, entitlements, and tenant memberships.
- added `/auth/me` profile endpoint and global exception handler.


v17 fixes:
- Added API Gateway global CORS for `http://localhost:3000`.
- Added intake-service CORS config for direct local testing.
- Updated intake-service security to allow `OPTIONS` preflight and multipart upload path.
- Updated `/api/files/upload` to accept the `type` parameter sent by the React UI.
- Intake now respects the requested file type and falls back to filename detection.
