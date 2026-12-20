# Testa

Testa is a project and requirements management application with a Spring Boot API, a React frontend, and PostgreSQL storage. This guide is for developers who need to run the current application locally.

## Requirements

- Git
- Docker Desktop installed and running (or Docker Engine with the Compose plugin)

Docker commands need a running Docker engine. On macOS, open Docker Desktop and wait until it reports that the engine is running before starting the application. You can check it in a terminal with:

```sh
docker info
```

If this says it cannot connect to the Docker daemon, Docker Desktop has not finished starting or the selected Docker context is unavailable. Start/restart Docker Desktop, wait for it to become ready, then retry.

## Start everything with Docker Compose

Run these commands from the repository root (the directory containing `docker-compose.yml`):

```sh
docker compose up --build
```

The first run builds the frontend and backend images. Compose then starts the services in this order:

1. **PostgreSQL** creates the `testa` database in its container.
2. **Spring Boot backend** waits for PostgreSQL, then Hibernate creates or updates tables from the JPA entities.
3. **Frontend** waits until the backend health check succeeds. Nginx serves the site and forwards `/api` requests to the backend, so browser requests stay on one origin.

No separate PostgreSQL installation or manual database/table creation is needed. Keep this terminal open to see service logs. Open the application at <http://localhost:5173>. The backend API is also exposed at <http://localhost:8080> for local development and API tools.

### First login

On the first start with an empty database, Testa creates its protected system account:

| Field | Local default |
| --- | --- |
| Email | `admin@testa.local` |
| Password | `TestaLocal2026!` |

The system account has full administrative access and cannot be deactivated or deleted. Change its password from the application after signing in if needed.

Optional: copy `.env.example` to `.env` in the repository root before first startup to choose local database and system account credentials. Compose reads `.env` automatically. Do not commit `.env`. The system account initializer only creates the account when it is absent; changing `SYSTEM_ACCOUNT_PASSWORD` after the account has already been created will not reset its stored password.

## Database data and reset

PostgreSQL data lives in the named Docker volume `testa-postgres-data`, so it remains available when containers are recreated.

Stop the services and keep data:

```sh
docker compose down
```

Start them again:

```sh
docker compose up
```

To remove the local database and all Testa data, including the system account, remove the volume:

```sh
docker compose down --volumes
```

The next `docker compose up --build` creates a fresh database and system account. This reset is destructive to local data.

## Run the frontend with Vite

Use this when you want Vite hot reload while PostgreSQL and the backend remain in Docker. From the repository root, start the backend dependencies:

```sh
docker compose up --build postgres backend
```

In a second terminal, start the frontend:

```sh
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies API requests to `http://localhost:8080`.

## External tester service

The tester is an independent service and is intentionally not included in this Compose setup. Testa's project, user, requirement, scenario, and unit-test management can run without it; unit-test discovery and execution need the tester service.

When the tester service is available, set `TESTER_BASE_URL` and `TESTER_API_TOKEN` in the root `.env` file and recreate/restart the backend:

```sh
docker compose up -d --force-recreate backend
```

The token is used for server-to-server requests from the Testa backend to the external tester. Do not put it in frontend code.

## Common commands

```sh
# Follow logs
docker compose logs -f

# Follow just the backend logs
docker compose logs -f backend

# Stop containers (keeps database data)
docker compose down

# Rebuild images after changing Dockerfile/build inputs
docker compose up --build
```

The frontend-specific notes are in [frontend/README.md](frontend/README.md).
