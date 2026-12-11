# lendme

## Run with Docker

Needs Docker with Compose v2. By default the API container uses the PostgreSQL
installed on your machine (the same database as `./mvnw spring-boot:run`):

```bash
cp .env-example .env        # then fill in DB_USERNAME, DB_PASSWORD, JWT_SECRET and (optionally) MAIL_*
docker compose up -d --build
docker compose logs -f backend
```

- API: http://localhost:8080/api/v1 (Swagger UI under http://localhost:8080)
- Your Postgres must accept connections from Docker (listen on more than
  127.0.0.1 and allow the Docker network in `pg_hba.conf`).
- No Postgres installed? Use the bundled one:
  `DB_HOST=postgres docker compose --profile db up -d --build`
- Stop: `docker compose down`

The frontend has its own `docker-compose.yml` in the `lendme-frontend` repo.

## Design (UML)

Class, state and sequence diagrams of the code are in [`docs/uml`](docs/uml/README.md).
