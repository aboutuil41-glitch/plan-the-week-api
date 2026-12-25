# Plan the Week API

Spring Boot modular monolith (Spring Modulith). Needs Java 17 or later and
Docker running.

- Run: `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`)
- Test: `./mvnw verify`
- Health check: http://localhost:8080/actuator/health

## Profiles

- `dev` (default): readable logs, detailed health
- `prod`: JSON logs, health status only. Set `SPRING_PROFILES_ACTIVE=prod`

Secrets come from environment variables and are never committed. `prod` needs
`DB_URL` (`jdbc:postgresql://host:5432/name`), `DB_USERNAME` and `DB_PASSWORD`.

## Database

`spring-boot:run` starts PostgreSQL from `compose.yaml` and connects to it. Data
is kept between runs; `docker compose down -v` deletes it. If port 5432 is taken,
set `DB_PORT`.

Flyway applies the files in `src/main/resources/db/migration` at startup. Never
edit a migration that has already run: add a new one. Tests use their own
throwaway PostgreSQL container.

## API

| Method | Path | Does |
|---|---|---|
| GET | `/api/recipes?page=0&size=20` | List recipes, newest first |
| GET | `/api/recipes/{id}` | Read one |
| POST | `/api/recipes` | Create |
| PUT | `/api/recipes/{id}` | Replace everything, including the ingredients |
| DELETE | `/api/recipes/{id}` | Delete |

A recipe needs at least one ingredient. `unit` and `notes` are optional:

```json
{
  "name": "Harira",
  "servings": 6,
  "ingredients": [
    { "name": "Chickpeas", "amount": 200, "unit": "g" },
    { "name": "Tomatoes", "amount": 4 }
  ]
}
```

Errors use the ProblemDetail format. There is no login yet, so anyone who can
reach the API can change any recipe.

## Modules

Each package under `com.plantheweek` is a module: `accounts`, `recipes`,
`planner`, `shopping`, `discover`, `moderation`. `ModularityTests` fails if a
module uses another module's internal classes. `shared` holds code every module
can use, such as `AuditedEntity`.

Inside a module, everything lives under `internal`, split into `controller`,
`service`, `repository`, `entity`, `dto` and `mapper`. Other modules cannot use
it. Whatever a module offers to the others goes directly in its own package, for
example `com.plantheweek.recipes`.
