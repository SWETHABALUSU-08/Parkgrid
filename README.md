# ParkGrid Solutions

A runnable smart-parking reference implementation with React/Vite frontend and Spring Boot microservices.

## Stack
React + Vite, Spring Boot 3.4, Spring Cloud 2024, MySQL 8.4, Eureka, Gateway, JWT, OpenFeign, Docker.

## Run everything
1. Install Docker Desktop.
2. Keep `.env` in the project root and change secrets if this leaves your machine.
3. Run:

```bash
docker compose up --build
```

Frontend: http://localhost:5173
Gateway: http://localhost:8080
Eureka: http://localhost:8761

Default demo admin is created automatically:
- email: admin@parkgrid.com
- password: admin123

Register a normal user from the UI.

## Local frontend
```bash
cd frontend
npm install
npm run dev
```
Set `VITE_API_URL=http://localhost:8080` in `.env`.

## Local backend
Run each Maven service from `backend` after setting MySQL and Eureka environment values. Docker is recommended because the compose file supplies the service names and database.

## Databases
One MySQL server creates four logical databases:
- parkgrid_auth
- parkgrid_parking
- parkgrid_booking
- parkgrid_billing

Each service owns its schema and does not directly access another service's database.

## Important note
This is a project starter/reference implementation intended for development/demo use. Before production, add refresh tokens, secret management, HTTPS, stronger concurrency/locking guarantees, migrations (Flyway/Liquibase), observability, payment integration, and comprehensive integration/load tests.
