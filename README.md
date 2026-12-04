# Lugares

A map-first catalogue for the places worth knowing.

**Lugares** is a small full-stack web application for collecting and exploring points of interest. Sign in to browse places on an interactive OpenStreetMap map or a searchable list, and manage places, categories, users, roles and permissions from a clean admin workspace. The interface is written in Spanish.

---

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Quick start with Docker](#quick-start-with-docker)
- [Configuration](#configuration)
- [Accounts, roles and permissions](#accounts-roles-and-permissions)
- [API overview](#api-overview)
- [Database and migrations](#database-and-migrations)
- [Project structure](#project-structure)
- [Local development without Docker](#local-development-without-docker)
- [Troubleshooting](#troubleshooting)
- [Security notes](#security-notes)

---

## Features

- **Interactive map** — Leaflet + OpenStreetMap tiles with a pin per place, popups, and automatic zoom to fit the current results.
- **List and search** — switch between map and list views, and filter places by name or description as you type.
- **Place management** — create, edit and delete places with a name, description, coordinates and category.
- **Categories** — group places under categories to keep the catalogue organised.
- **Users and access control** — accounts with BCrypt-hashed passwords, roles, and granular permissions enforced by the API.
- **JWT authentication** — stateless login tokens (HS256, 12-hour expiry), stored in the browser and sent as `Authorization: Bearer …`.
- **Demo data** — the first launch seeds sample places and a ready-to-use administrator account: **`admin` / `changeme1`**.
- **One-command stack** — PostgreSQL, the API and the web app all start together with Docker Compose.

## Tech stack

| Layer          | Technology                                                                 |
| -------------- | -------------------------------------------------------------------------- |
| Frontend       | Vue 3 (Composition API), Vite 6, Leaflet 1.9, plain CSS                     |
| Web server     | nginx 1.27 (serves the built SPA and proxies `/api`)                        |
| Backend        | Java 21, Spring Boot 4, Spring Web, Spring Data JPA, Spring Security        |
| Auth           | Spring Security OAuth2 Resource Server, JWT (HS256), BCrypt                 |
| Database       | PostgreSQL 17, Flyway migrations                                            |
| Orchestration  | Docker Compose                                                              |

## Architecture

```text
                     Docker Compose network
┌──────────────┐        ┌────────────────────┐        ┌──────────────────┐
│   Browser    │  :8081 │      frontend      │  /api  │     backend      │
│              ├───────►│  nginx + Vue SPA   ├───────►│  Spring Boot API │
└──────────────┘        └────────────────────┘        └────────┬─────────┘
                                                               │ JDBC
                                                               ▼
                                                      ┌──────────────────┐
                                                      │  postgres:17     │
                                                      │  volume: data    │
                                                      └──────────────────┘
```

- The browser talks only to nginx on port **8081**.
- nginx serves the compiled Vue app and forwards everything under `/api/` to the backend.
- The backend owns the database schema through Flyway and validates it with Hibernate (`ddl-auto: validate`).
- PostgreSQL data lives in the `postgres_data` Docker volume, so it survives container restarts.

## Quick start with Docker

### Prerequisites

- Docker Engine with Compose v2 (`docker compose version`)
- Internet access for the initial image and dependency downloads, and for OpenStreetMap map tiles
- Ports **8081**, **8080** and **5432** free on your machine

### Start the stack

From the project root:

```bash
docker compose up --build
```

The first build downloads Maven and npm dependencies, so it takes a few minutes. Wait until the backend has finished starting (a log line containing `Started LugaresApplication`) and the frontend container is up.

Then open:

**<http://localhost:8081>**

### Default credentials

The database migration seeds an administrator account. Sign in with:

| Username | Password    |
| -------- | ----------- |
| `admin`  | `changeme1` |

Change this password after your first login (see [Accounts, roles and permissions](#accounts-roles-and-permissions)). It is a convenience for local development only.

### Run in the background

```bash
docker compose up --build -d     # start detached
docker compose logs -f backend   # follow the API logs
docker compose down              # stop the stack (data is kept)
docker compose down -v           # stop and delete the database volume
```

> **Note:** `docker compose down -v` permanently removes all places, users and settings stored in PostgreSQL. On the next start, Flyway recreates and reseeds the database.

### Services and ports

| Service    | Container port | Host port | Purpose                                  |
| ---------- | -------------- | --------- | ---------------------------------------- |
| `frontend` | 80             | **8081**  | Web app + reverse proxy for `/api`       |
| `backend`  | 8080           | **8080**  | REST API (exposed for debugging with curl or API clients) |
| `postgres` | 5432           | **5432**  | PostgreSQL database                      |

Only the frontend is needed for normal use; the other two are exposed for debugging and database tools.

## Configuration

Runtime settings are defined in [`docker-compose.yml`](docker-compose.yml):

| Variable                    | Default (Compose)                  | Description                                        |
| --------------------------- | ---------------------------------- | -------------------------------------------------- |
| `POSTGRES_DB`               | `lugares`                          | Database name created by the Postgres image        |
| `POSTGRES_USER`             | `lugares`                          | Database user                                      |
| `POSTGRES_PASSWORD`         | `lugares`                          | Database password                                  |
| `SPRING_DATASOURCE_URL`     | `jdbc:postgresql://postgres:5432/lugares` | JDBC URL used by the backend                |
| `SPRING_DATASOURCE_USERNAME`| `lugares`                          | Database user for the backend                      |
| `SPRING_DATASOURCE_PASSWORD`| `lugares`                          | Database password for the backend                  |
| `JWT_SECRET`                | `local-dev-jwt-secret-key-32bytes!`| HMAC key for signing tokens — **must be ≥ 32 bytes** |

To change a value, edit the `environment:` block in `docker-compose.yml` (or add a `docker-compose.override.yml`) and restart with `docker compose up -d`. If you change the database name or credentials, update both the `postgres` and `backend` services so they stay in sync.

The backend also accepts every standard Spring Boot setting; see [`backend/src/main/resources/application.yml`](backend/src/main/resources/application.yml) for its local defaults.

## Accounts, roles and permissions

Access is role-based. A user has roles; each role bundles permissions; the API checks permissions per endpoint.

| Permission      | Allows                                                                 |
| --------------- | ---------------------------------------------------------------------- |
| `read lugares`  | View places (`GET /api/lugares`) and categories (`GET /api/categorias`) |
| `write lugares` | Create, update and delete places                                       |
| `manage`        | Manage categories and administer users, roles and permissions          |

Two roles ship with the app:

| Role                | Permissions                                      |
| ------------------- | ------------------------------------------------ |
| `read-only lugares` | `read lugares`                                   |
| `edit lugares`      | `read lugares`, `write lugares`, `manage`        |

The seeded administrator account is the user **`admin`** with the password **`changeme1`**, and it has the `edit lugares` role, so it can reach every section of the app. To change its password, sign in, open **Usuarios y permisos → Usuarios**, edit `admin`, enter a new password and save. New passwords must be at least 8 characters.

Administrators can create additional users and roles from the same screen. Use the **Permisos** tab to review the permissions available when building a role; include `manage` on a role if its users should administer accounts and categories.

## API overview

All endpoints are under `/api`. Requests other than login require `Authorization: Bearer <token>`.

| Method                 | Endpoint             | Required permission              |
| ---------------------- | -------------------- | -------------------------------- |
| `POST`                 | `/api/auth/login`    | Public — returns a JWT           |
| `GET`                  | `/api/hello`         | Public — demo database check     |
| `GET`                  | `/api/lugares`       | `read lugares`                   |
| `GET`                  | `/api/lugares/{id}`  | `read lugares`                   |
| `POST/PUT/DELETE`      | `/api/lugares[/{id}]`| `write lugares`                  |
| `GET`                  | `/api/categorias`    | `read lugares` or `manage`       |
| `POST/PUT/DELETE`      | `/api/categorias[/{id}]` | `manage`                     |
| `GET/POST/PUT/DELETE`  | `/api/usuarios[/{id}]` | `manage`                       |
| `GET/POST/PUT/DELETE`  | `/api/roles[/{id}]`  | `manage`                         |
| `GET/POST/PUT/DELETE`  | `/api/permisos[/{id}]` | `manage`                       |

**Login example**

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"changeme1"}'
```

The response contains a `token`. Use it on subsequent calls:

```bash
curl http://localhost:8081/api/lugares \
  -H "Authorization: Bearer <token>"
```

Invalid credentials return `401`; a valid token without the required permission returns `403`.

## Database and migrations

Flyway runs automatically when the backend starts, so the schema is always created and upgraded for you. Migrations live in [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration):

| Migration                      | What it does                                                    |
| ------------------------------ | --------------------------------------------------------------- |
| `V1__init.sql`                 | Demo `greetings` table used by `/api/hello`                      |
| `V2__lugares_usuarios.sql`     | Core schema: places, categories, users, roles, permissions       |
| `V3__usuario_password.sql`     | Password hashes and the seeded `admin` account                   |
| `V4__seed_lugares.sql`         | Category and five sample places (Paterna, Valencia, Paris, San Francisco, London) |
| `V5__manage_permission.sql`    | Adds `manage` and grants it to the `edit lugares` role          |

Because Hibernate runs with `ddl-auto: validate`, change the schema by adding a new Flyway migration rather than editing an existing one — and never edit a migration that has already been applied to a database you care about.

To explore the database directly:

```bash
docker compose exec postgres psql -U lugares -d lugares
```

## Project structure

```text
.
├── docker-compose.yml          # Postgres + backend + frontend
├── backend/
│   ├── Dockerfile              # Multi-stage Maven build → JRE image
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/lugares/   # Application, model, repository, service, security, web
│       └── resources/
│           ├── application.yml
│           └── db/migration/   # Flyway SQL migrations
└── frontend/
    ├── Dockerfile              # Vite build → nginx image
    ├── nginx.conf              # SPA fallback + /api reverse proxy
    ├── vite.config.js          # Dev proxy to localhost:8080
    └── src/
        ├── App.vue             # Login, navigation, management screens
        ├── PlaceMap.vue        # Leaflet map
        └── main.js
```

## Local development without Docker

Docker Compose is the recommended way to run Lugares. If you prefer to run the pieces directly, you need PostgreSQL, JDK 21 and Node.js 22.

**Database** — create a database and user matching the defaults, or point the backend at your own with the same `SPRING_DATASOURCE_*` variables.

**Backend**

```bash
cd backend
mvn spring-boot:run
```

The API listens on <http://localhost:8080>.

**Frontend**

```bash
cd frontend
npm install
npm run dev
```

Vite serves the app on <http://localhost:5173> and proxies `/api` to the backend on port 8080, so no extra configuration is needed.

## Troubleshooting

| Symptom | Likely cause and fix |
| ------- | -------------------- |
| `port is already allocated` | One of 8080, 8081 or 5432 is in use. Stop the other process or change the host side of the mapping in `docker-compose.yml`. |
| Backend exits with `JWT secret must be at least 32 bytes` | `JWT_SECRET` is too short. Use a longer value (32+ bytes) in `docker-compose.yml`. |
| Login fails with the seeded account | The database volume predates the seed migration or the password was changed. Inspect the `backend` logs for Flyway results, or reset the volume with `docker compose down -v` (destroys data). |
| Map is blank or tiles are grey | OpenStreetMap tiles are fetched from the internet; check connectivity or a blocking proxy. |
| Frontend loads but API calls fail | The backend may still be starting. Check `docker compose logs -f backend` and retry once it reports `Started LugaresApplication`. |
| Flyway validation error after changing SQL | An applied migration was modified. Restore the file, or for a throwaway local database recreate the volume with `docker compose down -v`. |

## Security notes

This project is set up for local development and demonstration. Before exposing it anywhere beyond your machine:

- Replace `JWT_SECRET` with a strong, randomly generated secret and keep it out of version control.
- Change the seeded `admin` password and review every account, role and permission.
- Use non-default database credentials, and avoid publishing port 5432 unless you need it.
- Put the app behind HTTPS (for example with a reverse proxy that terminates TLS) and review the login rate-limiting story, which is not built in.
- Back up the PostgreSQL volume before upgrades or destructive maintenance.
