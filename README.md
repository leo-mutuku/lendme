# lendme

## Run with Docker

Needs Docker with Compose v2. Starts PostgreSQL and the API:

```bash
cp .env-example .env        # then fill in DB_PASSWORD, JWT_SECRET and (optionally) MAIL_*
docker compose up -d --build
docker compose logs -f backend
```

- API: http://localhost:8080/api/v1 (Swagger UI under http://localhost:8080)
- Database: localhost:`POSTGRES_PORT` (default 5432; set e.g. `POSTGRES_PORT=5433` if a local Postgres already uses 5432)
- Stop: `docker compose down` (add `-v` to also delete the database volume)

The frontend has its own `docker-compose.yml` in the `lendme-frontend` repo.
