# Product Catalog

REST API (Spring Boot 4.1, Java 21) with a JavaFX desktop client.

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
- Async: Java has no async/await. Controllers return `CompletableFuture`, run on virtual threads.
  The client uses `HttpClient.sendAsync`.
- Schema is versioned with Flyway. Logging goes through Log4j2.

```bash
az group create -n catalog-rg -l southeastasia
az appservice plan create -n catalog-plan -g catalog-rg --is-linux --sku F1
az webapp create -n <app-name> -g catalog-rg -p catalog-plan --runtime "JAVA:21-java21"
```

4. Configure it:

```bash
az webapp config appsettings set -n <app-name> -g catalog-rg --settings \
  SPRING_PROFILES_ACTIVE=prod \
  DB_URL="jdbc:postgresql://<neon-host>/<database>?sslmode=require" \
  DB_USERNAME="<user>" DB_PASSWORD="<password>" \
  JWT_SECRET="<output of: openssl rand -base64 48>" \
  WEBSITES_CONTAINER_START_TIME_LIMIT=600
az webapp update -n <app-name> -g catalog-rg --https-only true
```

5. Deploy: `az webapp deploy -n <app-name> -g catalog-rg --type jar --src-path backend/target/catalog-api.jar`

Check the `https://<host shown by az webapp show>/actuator/health` address. Logs: `az webapp log tail -n <app-name> -g catalog-rg`.

The free F1 plan sleeps when idle and allows 60 CPU minutes a day, so the first request can be slow.

## Build the Windows exe

On Windows with JDK 21 and Maven:

```
mvn -f client/pom.xml clean package
jpackage --type app-image --name ProductCatalog --input client/target/app --main-jar product-client-1.0.0.jar --main-class com.productapp.client.Launcher --dest client/target/dist --java-options "-Dapi.url=https://<your-host>"
```

Zip the whole `client/target/dist/ProductCatalog` folder. `ProductCatalog.exe` inside it needs no Java installed.

Without a Windows machine: push to GitHub and download the `ProductCatalog-windows` artifact from the Actions tab.
Set a repository variable `API_URL` to preset the server address.
