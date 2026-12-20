# Testa frontend

The frontend connects to the Spring Boot backend. For local development, use the repository setup instructions in the root [README](../README.md).

To run Vite with the backend and PostgreSQL containers:

```sh
docker compose up --build postgres backend
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies API calls to the backend at `http://localhost:8080`.

To build the static frontend image as part of the full application:

```sh
docker compose up --build
```
