# Product Catalog

REST API (Spring Boot 4.1, Java 21) with a JavaFX desktop client.

## Render URL To Test for Backend

https://product-catalog-codeid-backend.onrender.com

You just need to run the app with JavaFX and fill the Server section with URL above.

## Run locally

Needs JDK 21 and Maven 3.9+. No database install: H2 writes to `backend/data/`.

1. `git clone <repo-url> && cd product-catalog`
2. `cd backend && mvn spring-boot:run`
3. In a second terminal: `cd client && mvn javafx:run`
4. Click **Register**, then **Log in**.

## API

| Method | Path | Notes |
|---|---|---|
| POST | /api/auth/register | `{"username","password"}` |
| POST | /api/auth/login | returns `token` |
| GET | /api/products | optional `name`, `minPrice`, `maxPrice`, `page`, `size` |
| GET | /api/products/{id} | |
| POST | /api/products | `{"name","description","price"}` |
| PUT | /api/products/{id} | |
| DELETE | /api/products/{id} | |

Product endpoints need `Authorization: Bearer <token>`. Errors use the problem+json format.

## Design

- Layers: controller, service, repository (Spring Data repository pattern). DTOs keep entities out of the API.
- Caching: Caffeine in memory for product reads and searches, cleared on every write.
- Async: Controllers return `CompletableFuture`, run on virtual threads.
  The client uses `HttpClient.sendAsync`.
- Schema is versioned with Flyway. Logging goes through Log4j2.

## Build the Windows exe

On Windows with JDK 21 and Maven:

```
mvn -f client/pom.xml clean package
jpackage --type app-image --name ProductCatalog --input client/target/app --main-jar product-client-1.0.0.jar --main-class com.productapp.client.Launcher --dest client/target/dist --java-options "-Dapi.url=https://<your-host>"
```

Zip the whole `client/target/dist/ProductCatalog` folder. `ProductCatalog.exe` inside it needs no Java installed.
