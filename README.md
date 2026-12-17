# Cab Service Management System

A Java 17 / Jakarta EE 10 (Servlets & JSP) web application for cab booking, driver dispatch, and receipt management backed by MySQL 8.

## Quick Start (Docker Compose)

```bash
docker compose up --build
```

Open `http://localhost:8080` (health check at `/health`).

## Free Cloud Deployment (Render + TiDB Cloud / Aiven Free MySQL)

1. **MySQL Database (Free Tier):** Create a free MySQL database on **TiDB Cloud Serverless** or **Aiven** and import `db.txt`.
2. **Render (Free Docker Web Service):** Deploy using `render.yaml` (`healthCheckPath: /health`, WAR deployed at `ROOT.war`).
3. **Environment Variables on Render:**
   - `DB_URL`: `jdbc:mysql://<HOST>:<PORT>/cabservice?useSSL=true&requireSSL=true&allowPublicKeyRetrieval=true`
   - `DB_USER`: your database username
   - `DB_PASSWORD`: your database password
