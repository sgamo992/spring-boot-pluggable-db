# Adding a database

The work is done when the new subclass of `ProductRepositoryContract` passes. If a case fails, fix the adapter, not the contract.

These two paths follow from the design of the template, but they have not been tried with a third database.

## A relational database (example: SQL Server)

The JPA adapter is reused.

1. **Profile:** add the constant to `DatabaseProfiles`, also in the `ALL` list, and to the `@Profile` of `JpaPersistenceConfig` and `JpaProductRepository`:

   ```java
   @Profile({DatabaseProfiles.POSTGRES, DatabaseProfiles.SQLSERVER})
   ```

2. **Dependencies:** driver (`mssql-jdbc`), Flyway module (`flyway-sqlserver`) and Testcontainers module (`testcontainers-mssqlserver`).
3. **Configuration:** `application-sqlserver.yml`, copied from `application-postgres.yml` with the same exclusions and its own variables.
4. **Migrations:** in `db/migration/sqlserver`, with the types of that database. The `sku` column needs a binary collation, and the unique constraint must be named `uk_products_sku`.
5. **Tests:** a subclass of the contract, modeled on `JpaProductRepositoryIT`.

Also check the special characters of `LIKE`: in SQL Server `[` is one too, and the contract does not test it yet.

## Another NoSQL database

It needs a new adapter.

1. **Dependencies:** Spring Data starter and Testcontainers module, if there is one.
2. **Profile:** constant in `DatabaseProfiles`, also in the `ALL` list, and `application-<profile>.yml`.
3. **Exclusions:** with one more starter in the classpath, `spring.autoconfigure.exclude` must be updated in **all** the `application-<database>.yml` files. Each one must exclude the other databases, and the lists are not merged across files.
4. **Adapter:** new package in `product.persistence` with the document, the Spring Data repository and the implementation of `ProductRepository`, modeled on `mongo`. The configuration goes in `config`, modeled on `MongoPersistenceConfig`.
5. **Transactions:** check that the database supports them and that a `PlatformTransactionManager` exists. Without one, `@Transactional` is ignored with no error: for MongoDB, `MongoProductRepositoryIT` checks it.
6. **Tests:** a subclass of the contract, modeled on `MongoProductRepositoryIT`.
