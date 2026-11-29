# ParkGrid — Railway deployment guide

This repository is prepared for a multi-service deployment in **one Railway project**. It contains the React frontend, API Gateway, Eureka Server, four Spring Boot business services, and MySQL schema initialization SQL. Railway still requires creating/configuring each service; uploading this ZIP does not automatically create all Railway services.

## Services to create in the same Railway project

Create these services from the same GitHub repository:

| Railway service | Root Directory | Dockerfile path (relative to root directory) | Public domain? |
|---|---|---|---|
| eureka-server | `/backend` | `/eureka-server/Dockerfile` | No |
| auth-service | `/backend` | `/auth-service/Dockerfile` | No |
| parking-service | `/backend` | `/parking-service/Dockerfile` | No |
| booking-service | `/backend` | `/booking-service/Dockerfile` | No |
| billing-service | `/backend` | `/billing-service/Dockerfile` | No |
| api-gateway | `/backend` | `/api-gateway/Dockerfile` | Yes |
| frontend | `/frontend` | `/Dockerfile` | Yes |
| MySQL | Add a Railway MySQL database | Railway-provided image | No |

For each Docker service, set its Root Directory and Dockerfile path as shown. The Dockerfiles build the required Maven module from source; they do not depend on prebuilt `target/*.jar` files.

## Variables

Use Railway's variable-reference picker to reference the MySQL service's generated values. The following are the variable names expected by this code:

### All four business services (auth, parking, booking, billing)
- `MYSQL_HOST` = MySQL service `MYSQLHOST`
- `MYSQL_PORT` = MySQL service `MYSQLPORT`
- `MYSQL_USER` = MySQL service `MYSQLUSER`
- `MYSQL_PASSWORD` = MySQL service `MYSQLPASSWORD`
- `EUREKA_URL` = `http://${{eureka-server.RAILWAY_PRIVATE_DOMAIN}}:8761/eureka/`

### API Gateway
- `EUREKA_URL` = `http://${{eureka-server.RAILWAY_PRIVATE_DOMAIN}}:8761/eureka/`
- `FRONTEND_URL` = the public HTTPS URL of the frontend service (for example `https://your-frontend-domain`)
- `JWT_SECRET` = the same strong random secret used by auth-service (at least 32 characters)

### Auth Service
- Add `JWT_SECRET` with exactly the same value as API Gateway.

### Booking Service optional integrations
- `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_PHONE_NUMBER`
- `TWILIO_ENABLED=false` unless valid Twilio credentials are configured
- `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`
- `MAIL_ENABLED=false` unless mail credentials are configured

### Frontend
- `API_GATEWAY_URL` = `https://${{api-gateway.RAILWAY_PUBLIC_DOMAIN}}`
- Generate a public domain for the frontend service. The Nginx container serves the React app and proxies `/api/*` to the API Gateway.

Generate a public domain for API Gateway too. Do not expose Eureka, MySQL, or the four business services publicly.

## Database initialization

The SQL file `backend/mysql/init.sql` creates the four schemas:

- `parkgrid_auth`
- `parkgrid_parking`
- `parkgrid_booking`
- `parkgrid_billing`

Railway's managed MySQL service may not automatically execute this repository's init SQL. After creating the MySQL service, connect to its database using Railway's Query/Connect feature and execute the contents of `backend/mysql/init.sql` once. The Spring Boot services then create/update tables through Hibernate (`ddl-auto: update`).

## Deployment order

1. Create MySQL and execute the four `CREATE DATABASE` statements from `backend/mysql/init.sql`.
2. Deploy `eureka-server` and create/confirm its private domain.
3. Add `EUREKA_URL` and database variables to the four business services; deploy them.
4. Deploy `api-gateway` with `EUREKA_URL`, `FRONTEND_URL`, and `JWT_SECRET`; generate its public domain.
5. Deploy `frontend` with `API_GATEWAY_URL`; generate its public domain.
6. Check `/actuator/health` on the gateway and inspect Railway logs for Eureka registration/database errors.

## Local Docker test

From the repository root, copy `.env.example` to `.env`, set a local `MYSQL_PASSWORD` and a strong `JWT_SECRET`, then run:

```bash
docker compose up --build
```

Open the frontend at `http://localhost:5173`; the Nginx container forwards `/api` requests to the gateway. The local MySQL port is `3307`.

## Important notes

- Keep `.env` files and credentials out of GitHub. Use Railway Variables for secrets.
- This package preserves the application source/features and changes deployment configuration only. Tests/builds could not be executed in this environment because Docker and Maven are not installed here; Railway build logs are the final verification.
- Optional email/SMS features remain in the code and are disabled by default until their provider credentials are supplied.
