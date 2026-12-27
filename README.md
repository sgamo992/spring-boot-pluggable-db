# Spring Boot Pluggable DB

A Spring Boot template with pluggable persistence: one codebase that runs on **PostgreSQL** or **MongoDB**, selected at startup by a Spring profile.

## Why

Choosing the database is often one of the first decisions of a project and one of the hardest to change, because its annotations, exceptions and quirks spread through the code. This template keeps them in one place and tests that every supported database behaves the same way.

It is for anyone starting a Java 21 and Spring Boot 4.2 service who wants to:

- offer the same application on different databases, depending on the customer or the environment;
- postpone the choice of the database, or keep it reversible in the code;
- start from a working example of ports and adapters, with tests on real databases.

## How it works

```text
        REST API  →  ProductService  →  ProductRepository (port)
                                                 ▲
                              ┌──────────────────┴──────────────────┐
                    JpaProductRepository                MongoProductRepository
                     profile "postgres"                     profile "mongo"
```

- **Port:** the domain defines the `ProductRepository` interface. The service and the API know nothing else about persistence.
- **Adapters:** each database family has its own implementation, with its own model and error translation.
- **Profile:** exactly one database profile must be active. With none, or with more than one, the application does not start and explains why.
- **Contract tests:** `ProductRepositoryContract` describes the behavior of the port and runs against every implementation. This is what guarantees the same results on both databases.

```text
com.example.template
├── config              database profiles, startup check, JPA and MongoDB configuration
└── product
    ├── domain          Product, ProductRepository (interface), exceptions
    ├── application     ProductService
    ├── web             controller, DTOs, error handling
    └── persistence
        ├── jpa         implementation for PostgreSQL
        │   ├── entity
        │   └── repository
        └── mongo       implementation for MongoDB
            ├── document
            └── repository
```

**Lombok** generates the constructors and loggers of the classes, so the IDE needs annotation processing enabled. Immutable data uses `record` instead.

## What it is not

- **It does not use several databases at the same time.** Each running instance works with one, and the startup check enforces it.
- **It does not move data between databases.** Changing profile connects the application to another database, which is empty or holds the data it already had.

## Quick start

You need JDK 21 and Docker running. Run the commands from the project folder; they work in both PowerShell and Bash.

**With PostgreSQL**

```powershell
docker compose --profile postgres up -d --wait
```

```powershell
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local,postgres"
```

**With MongoDB**

```powershell
docker compose --profile mongo up -d --wait
```

```powershell
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local,mongo"
```

The application listens on `http://localhost:8080`. Its status is at `/actuator/health`.

To stop the databases and keep their data:

```powershell
docker compose --profile postgres --profile mongo down
```

## Try the API

PowerShell:

```powershell
$p = Invoke-RestMethod http://localhost:8080/api/products -Method Post -ContentType application/json -Body '{"sku":"LAMP-1","name":"Desk lamp","price":19.90}'
```

```powershell
Invoke-RestMethod "http://localhost:8080/api/products/$($p.id)"
```

Bash:

```bash
curl -i -H 'Content-Type: application/json' -d '{"sku":"LAMP-1","name":"Desk lamp","price":19.90}' http://localhost:8080/api/products
curl 'http://localhost:8080/api/products?name=lamp&page=0&size=20'
```

| Method | Path | What it does |
|---|---|---|
| POST | `/api/products` | creates |
| GET | `/api/products/{id}` | reads |
| GET | `/api/products?name=&page=&size=` | searches by name, ordered by `sku` |
| PUT | `/api/products/{id}` | changes name and price |
| DELETE | `/api/products/{id}` | deletes |

An update requires the `version` received with the last read. If someone else has changed the product in the meantime, the response is 409 and the product must be read again.

## Configuration

The database profile can be combined with the one of the environment, for example `prod,mongo`:

| Profile | Purpose |
|---|---|
| `postgres` or `mongo` | selects the database |
| `local` | sets the variables below for the containers of `compose.yaml`; development only |
| others, such as `prod` | optional, each with its own `application-<name>.yml` |

Outside local development, set these environment variables:

| Variable | Profile | Example |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | all | `prod,postgres` |
| `POSTGRES_URL` | `postgres` | `jdbc:postgresql://host:5432/name` |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | `postgres` | |
| `POSTGRES_POOL_SIZE` | `postgres` | connections per instance, default 5 |
| `MONGO_URI` | `mongo` | `mongodb+srv://user:password@host/name` |

- The connection variables have no default. If `POSTGRES_URL` is missing the error is `'url' must start with "jdbc"`; if `MONGO_URI` is missing it is `The connection string is invalid`.
- MongoDB must be a replica set, even with a single node: transactions do not work without it.

## Tests

```powershell
./mvnw verify
```

This runs the unit tests (`*Test`) and the tests of both adapters on real databases (`*IT`), started by Testcontainers: Docker must be running, the containers of `compose.yaml` need not be. For the unit tests alone, without Docker, use `./mvnw test`.

## Use this template

On GitHub, press **Use this template** to create your own repository, then follow [Starting a new project](docs/new-project.md): what to rename and how to replace `Product` with your own entity.

If you only need one database, [Using a single database](docs/single-database.md) explains what to remove.

## Extend it

[Adding a database](docs/adding-a-database.md) covers both another relational database, which reuses the JPA adapter, and another NoSQL one. These paths follow from the design of the template but have not been tried with a third database.

## License

[MIT](LICENSE)
