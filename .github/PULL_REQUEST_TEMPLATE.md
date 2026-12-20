## Change Request Summary

<!-- One or two sentences: what changes and who is affected. Link the ticket / issue. -->

**Ticket / Issue:** 

## Change Type

- [ ] **CR** (Change Request: planned change to existing behaviour, fare rules or configuration)
- [ ] **Feature** (new capability)
- [ ] **Bugfix** (defect correction)
- [ ] **KTLO** (keep-the-lights-on: dependency bumps, maintenance, docs, CI)

**Risk:** [ ] Low  [ ] Medium  [ ] High

## Root Cause / Motivation

<!-- Bugfix: what failed, why, and how this change prevents it. CR / Feature: the business or operational reason. -->

## Impact Assessment

- [ ] **REST or SOAP contract** (`/api/v1/fare`, `/soap/fare`, WSDL) — external clients may break; requires explicit sign-off
- [ ] Booking state machine or dispatch rules
- [ ] Flyway migration added (`backend/src/main/resources/db/migration/`)
- [ ] Security config (JWT, roles, CORS)
- [ ] Angular SPA (`frontend/`)
- [ ] New or changed environment variables (documented in `backend/.env.example` / `render.yaml`)
- [ ] Change targets `main` (Spring Boot), not `legacy-jsp`

## Automated Validation Checklist

- [ ] **Unit / integration tests:** `cd backend && mvn -B test package` passes (JUnit 5 on H2)
- [ ] **Frontend build:** `cd frontend && npm run build` passes
- [ ] **Postman / API validation:** `npx newman run postman/cab-service.postman_collection.json --env-var "baseUrl=http://localhost:8080"` passes (REST fare, SOAP envelope and WSDL)
- [ ] **Security / secrets:** Gitleaks CI job green; no `.env`, `JWT_SECRET` or database credentials committed
- [ ] **Observability:** `GET /health` returns `200`, `GET /api/v1/metrics` returns JVM telemetry, `GET /soap/fare?wsdl` serves the WSDL

## Evidence

<!-- Screenshots, Newman summary, Swagger output, or log excerpts. -->

## Rollback Plan

<!-- Fill in the exact steps for this change. Defaults: -->

1. **Backend (Render):** roll back to the previous deploy (Deploys → Rollback), or `git revert <sha>` and push.
2. **Database (Neon + Flyway):** Flyway migrations are forward-only. A rolled-back app must still run on the newer schema, so migrations must be backward compatible (additive). If not, write the compensating migration now: . Take a Neon branch before deploying destructive migrations.
3. **Frontend (Vercel):** promote the previous production deployment.
4. **Verify after rollback:** `/health` 200, Newman REST + SOAP suite green, demo customer can book a ride.

## Post-Deployment Verification

- [ ] `/version` matches this release
- [ ] Demo Customer and Demo Dispatcher logins work on the live SPA
- [ ] portfolio-hub status badge shows `UP`
