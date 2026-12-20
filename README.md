# Cab Service Management System

**Cab booking and dispatch platform: customers request rides, the nearest available driver is auto-assigned, dispatchers manage the queue, and fares are quoted through both REST and SOAP 1.1 contracts.**

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-19_standalone-DD0031?logo=angular&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-migrations-CC0200?logo=flyway&logoColor=white)
![SOAP](https://img.shields.io/badge/API-REST_+_SOAP_1.1-555555)
![JUnit](https://img.shields.io/badge/Tests-JUnit_5_+_H2-25A162?logo=junit5&logoColor=white)

> **Live Demo:** Deploying Soon (Angular on Vercel + Spring Boot Docker on Render + Neon PostgreSQL). The free Render instance sleeps when idle, so the first request may take about 30 seconds.

## 1-Click Demo Credentials

Seeded on first start when `SEED_DEMO_DATA=true`. The Angular login page has **Demo Customer** and **Demo Dispatcher** buttons. Shared password: `Demo@12345` (override with `DEMO_PASSWORD`).

| Role | Email | Password | Can do |
|---|---|---|---|
| Customer | `demo.customer@cabservice.demo` | `Demo@12345` | Request ride, track status, cancel, view receipt |
| Dispatcher | `demo.dispatcher@cabservice.demo` | `Demo@12345` | Auto-dispatch, manual assign, update status |
| Admin | `demo.admin@cabservice.demo` | `Demo@12345` | Everything a dispatcher can |

Four drivers (2 Car, 1 TukTuk, 1 Van) are seeded around Colombo.

**15-second tour:** public fare estimator (try REST and SOAP) → Demo Customer → request a ride (auto-assigned) → Demo Dispatcher → move it `ASSIGNED → IN_PROGRESS → COMPLETED`.

## Before → After Migration Story

| | Before (`legacy-jsp` branch) | After (`main`) |
|---|---|---|
| Runtime | Java 17, Jakarta EE 10 Servlets/JSP on Tomcat 10 (WAR) | Java 21, Spring Boot 3.4 executable JAR |
| UI | Server-rendered JSP pages | Angular 19 standalone SPA (`frontend/`) |
| Database | MySQL, schema from `db.txt` | PostgreSQL (Neon), versioned Flyway migrations |
| Auth | Servlet security filter | Spring Security + stateless JWT, roles `CUSTOMER`, `DISPATCHER`, `ADMIN` |
| Booking flow | Booking and fare pages | Explicit state machine + Haversine nearest-available-driver dispatch |
| Contracts | REST `/api/v1/fare`, SOAP `/soap/fare?wsdl` | **Same paths kept**, so the Postman collection and SoapUI checks still apply |
| Tests | JUnit 5 | JUnit 5 + Spring Boot tests on in-memory H2 |
| API docs | Postman collection | Postman collection + Swagger UI (springdoc) |

The migration was a rewrite behind stable contracts: the fare REST and SOAP endpoints kept their paths and formula so existing API clients didn't need changes. The original app is preserved unchanged on the `legacy-jsp` branch. The root-level `Dockerfile`, `docker-compose.yml` and `db.txt` on `main` still belong to the legacy build; the Phase 2 backend builds from `backend/Dockerfile` (used by `render.yaml`).

## Architecture

```mermaid
flowchart LR
    SPA["Angular 19 SPA<br/>Vercel<br/>API_URL baked in at build"]
    SOAPC["SOAP / Postman clients"]
    subgraph Render["Render Docker: Spring Boot 3.4 (Java 21)"]
        SEC["Spring Security<br/>JWT filter, CORS"]
        REST["REST controllers<br/>/api/v1/auth, /bookings,<br/>/drivers, /fare"]
        SOAP["SOAP 1.1 endpoint<br/>/soap/fare + WSDL"]
        SVC["Booking state machine<br/>nearest-driver dispatch,<br/>fare calculator"]
        ACT["Actuator health<br/>/health, /version, /api/v1/metrics"]
    end
    DB[("Neon PostgreSQL<br/>Flyway migrations")]
    SPA -->|"HTTPS + Bearer JWT"| SEC
    SOAPC --> SOAP
    SEC --> REST --> SVC
    SOAP --> SVC
    SVC -->|Spring Data JPA| DB
```

## Key Engineering Decisions & Trade-offs

- **Contract-first migration.** Keeping `/api/v1/fare` and `/soap/fare` identical let the rewrite be validated with the same Postman collection used against the legacy app. Supporting SOAP 1.1 alongside REST costs extra code, but it reflects the enterprise/telco integrations this project is meant to demonstrate.
- **Flyway owns the schema.** `ddl-auto: none` means Hibernate never alters tables; every change is a versioned migration that runs on startup. Schema changes take more ceremony, but production and local databases can't drift.
- **Explicit booking state machine.** `REQUESTED → ASSIGNED → IN_PROGRESS → COMPLETED`, or `CANCELLED` before completion. Invalid transitions return `409 Conflict`, customers may only cancel, and a customer asking for someone else's booking gets `404` so booking ids can't be probed. Trip distance and nearest-driver selection both use Haversine (straight-line) distance, which is fine for a demo but ignores road routing.
- **Fare maths is deterministic.** `(base + perKm × distance) × 1.25 if peak`, rounded half-up to 2 decimals in LKR (Car: 250 + 115/km). The formula lives in one `FareService` using `BigDecimal` (no floating-point drift) and rejects distances ≤ 0 or > 1000 km.
- **Tests run on H2, production runs on PostgreSQL.** `mvn test` needs no database, which keeps CI fast. The trade-off is that PostgreSQL-specific behaviour is not covered by the test suite.

## Local Quick Start

```bash
docker run -d --name cab-pg -e POSTGRES_USER=cabservice -e POSTGRES_PASSWORD=change-me -e POSTGRES_DB=cabservice -p 5432:5432 postgres:16-alpine
cd backend && JWT_SECRET="$(openssl rand -base64 48)" DB_PASSWORD=change-me mvn spring-boot:run   # :8080
cd frontend && npm install && npm start                                                            # :4200
```

See `backend/.env.example` and `frontend/.env.example` for every variable.

## API & Observability Endpoints

| Endpoint | Auth | Notes |
|---|---|---|
| `GET /health` | public | Delegates to Actuator (Render health check) |
| `GET /version` | public | App version |
| `GET /api/v1/metrics` | public | JVM / request metrics |
| `GET /swagger-ui.html` | public | Swagger UI (springdoc) |
| `GET /soap/fare?wsdl`, `POST /soap/fare` | public | SOAP 1.1 fare quote |
| `GET/POST /api/v1/fare` | public | `GET ?vehicleType=Car&distanceKm=12.5&peak=false` |
| `POST /api/v1/auth/login`, `/register` | public | Register always creates a `CUSTOMER` |
| `POST /api/v1/bookings` | any user | Creates `REQUESTED`, auto-assigns nearest driver |
| `GET /api/v1/bookings`, `/bookings/{id}` | any user | Customers see only their own |
| `POST /api/v1/bookings/{id}/dispatch`, `/assign` | dispatcher/admin | Auto or manual (`{"driverId": 1}`) |
| `PATCH /api/v1/bookings/{id}/status` | any user | Customers may only cancel |
| `GET /api/v1/drivers` | dispatcher/admin | Driver list |

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo.customer@cabservice.demo","password":"Demo@12345"}'
```

## Tests

```bash
cd backend && mvn -B test package     # H2, no database needed
cd frontend && npm run build
```

CI runs Gitleaks, the Maven build and tests (Temurin 21), the Angular build and a Docker build of `backend/`.

## Free Cloud Deployment (Render + Neon + Vercel)

1. **Neon:** create a free PostgreSQL database.
2. **Render:** deploy with `render.yaml` (Docker from `backend/`, `healthCheckPath: /health`). Set `DATABASE_URL` (`jdbc:postgresql://<HOST>/<DB>?sslmode=require`), `DB_USER`, `DB_PASSWORD` and `CORS_ALLOWED_ORIGINS`. `JWT_SECRET` is generated by Render. Flyway creates the schema on startup.
3. **Vercel:** import `frontend/`, set `API_URL` to the Render URL before building.
