# Using a single database

If the project will always use the same database, it is best to remove the other one and, with it, the choice by profile.

## 1. Remove the database you do not need

| | To keep PostgreSQL, delete | To keep MongoDB, delete |
|---|---|---|
| Package, in main and test | `product.persistence.mongo` | `product.persistence.jpa` |
| Class in `config` | `MongoPersistenceConfig` | `JpaPersistenceConfig` |
| Resources | `application-mongo.yml` | `application-postgres.yml`, `db/migration` |
| Dependencies | `spring-boot-starter-data-mongodb`, `spring-boot-starter-data-mongodb-test`, `testcontainers-mongodb` | `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`, `postgresql`, `flyway-database-postgresql`, `spring-boot-starter-data-jpa-test`, `testcontainers-postgresql` |
| `compose.yaml` | service `mongo`, volume `mongo-data` | service `postgres`, volume `postgres-data` |
| `application-local.yml` | `MONGO_URI` | `POSTGRES_*` |

## 2. Remove the choice by profile

1. Move the content of the remaining `application-<database>.yml` to `application.yml`, without the `spring.autoconfigure.exclude` block, and delete that file.
2. Delete `DatabaseProfiles`, `DatabaseProfileGuard`, `DatabaseProfileGuardTest` and `META-INF/spring.factories`.
3. Remove `@Profile(DatabaseProfiles...)` from the configuration left in `config` and from the implementation of `ProductRepository`, and `@ActiveProfiles(DatabaseProfiles...)` from the tests.
4. In `compose.yaml` remove the `profiles` line: `docker compose up -d --wait` is then enough.

Locally, start the application with the `local` profile alone. `./mvnw verify` must pass again. All that is left to clean up are the comments that mention the other database and the instructions in `README.md`.

It is worth keeping the `ProductRepository` interface and the contract: they make it possible to test the service without a database.
