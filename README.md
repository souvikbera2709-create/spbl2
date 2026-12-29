# Independent Makers Marketplace

Spring Boot backend API for the **Independent Makers Marketplace** (Lab 02 foundation).  
It provides a persisted seller directory (`SellerProfile`) and product catalog (`Product`) with DTO-based REST APIs, search by category/tag, owner lookups, and a clean architecture designed to evolve smoothly into Lab 3 and the full Final Project Brief.

## Tech Stack

- **Java 21 target** (verified running on JDK 26.0.1 via Maven `--release 21`)
- **Spring Boot 4.2.1** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-h2console`)
- **Database:** File-backed **H2** by default so data survives restarts with zero external setup; **PostgreSQL** profile pre-configured for Lab 3 / production
- **Build tool:** Maven Wrapper (`./mvnw` / `mvnw.cmd`)
- **Base package:** `edu.sst.independentmakersmarketplace`
- **Entry point:** `edu.sst.independentmakersmarketplace.IndependentMakersMarketplaceApplication`

## Project Structure

```text
src/main/java/edu/sst/independentmakersmarketplace/
├── IndependentMakersMarketplaceApplication.java
├── controller/
│   ├── SellerProfileController.java   # /api/profiles
│   └── ProductController.java         # /api/listings
├── dto/
│   ├── SellerProfileCreateRequest.java
│   ├── SellerProfileReplaceRequest.java
│   ├── SellerProfilePatchRequest.java
│   ├── SellerProfileResponse.java
│   ├── ProductCreateRequest.java
│   ├── ProductReplaceRequest.java
│   ├── ProductPatchRequest.java
│   └── ProductResponse.java
├── entity/
│   ├── SellerProfile.java
│   └── Product.java
├── repository/
│   ├── SellerProfileRepository.java
│   └── ProductRepository.java
└── service/
    ├── SellerProfileService.java
    ├── ProductService.java
    └── ServiceValidation.java         # Shared input validation & normalization helpers
```

## Setup and Database Instructions

### Prerequisites

- Java 21+ (tested with JDK 26.0.1)
- No global Maven installation needed — use `./mvnw` (macOS/Linux) or `mvnw.cmd` (Windows)

> On macOS, if `java` is not on your `PATH`, set `JAVA_HOME`:
> ```bash
> export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home
> ```

### Run with Default Relational Database (File-Backed H2)

```bash
./mvnw spring-boot:run
```

- API base URL: `http://localhost:8080`
- Database file: `./data/independent_makers_marketplace.mv.db` (ignored by git; persists across restarts)
- H2 Web Console: `http://localhost:8080/h2-console`
  - **JDBC URL:** `jdbc:h2:file:./data/independent_makers_marketplace`
  - **Username:** `sa`
  - **Password:** *(blank)*

### Optional: Run with PostgreSQL Profile

PostgreSQL driver and profile configuration are already included in `src/main/resources/application-postgres.properties`:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/independent_makers_marketplace
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Run Automated Tests

```bash
./mvnw test
```

Tests run against an isolated in-memory H2 database (`src/test/resources/application.properties`), leaving `./data/` untouched.

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Path | Service Method | Success | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` | Create a new seller profile |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | List all seller profiles (`[]` when empty) |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | Get a seller profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | Replace the full editable state of a profile |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | Partially update supplied fields of a profile |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` | Find profiles matching a complete category tag (case-insensitive, distinct) |

### Product Listings (`/api/listings`)

| Method | Path | Service Method | Success | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` | Create a product listing for an existing seller |
| `GET` | `/api/listings` | `findAll` | `200 OK` | List all product listings (`[]` when empty) |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | Get a product listing by ID |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | Replace the full editable state of a listing |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | Partially update supplied fields of a listing |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` | Find listings matching a complete tag (case-insensitive, distinct) |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | List products owned by an existing seller (`404` if seller missing, `[]` if seller has no listings) |

### Error Status Codes

- `400 Bad Request` — Invalid input (missing body, blank required text, malformed email, blank tag entry, missing/blank `tag` query parameter, non-positive ID or `ownerId`, or values exceeding column lengths)
- `404 Not Found` — Missing seller profile, product listing, or owner ID
- `409 Conflict` — Duplicate contact email (checked case-insensitively on create, replace, and patch; updating a profile with its own email is allowed)

No `@RestControllerAdvice` global error handler is included in Lab 02; services throw `ResponseStatusException` with descriptive messages exposed via `server.error.include-message=always`.

## Walkthrough Examples (`curl`)

### 1. Create Clay Studio

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "description": "Makes ceramic kitchenware",
    "categories": ["ceramics"]
  }'
```

### 2. Create Glazed tea mug under Clay Studio (`ownerId: 1`)

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "tags": ["drinkware"],
    "ownerId": 1
  }'
```

### 3. Search by mixed-case tag and retrieve through owner

```bash
curl "http://localhost:8080/api/profiles/search?tag=CeRaMiCs"
curl "http://localhost:8080/api/listings/search?tag=DrInKwArE"
curl "http://localhost:8080/api/listings/by-owner/1"
```

### 4. Replace (`PUT`) vs Partial Update (`PATCH`)

```bash
# PUT replaces all editable fields while preserving the generated ID
curl -X PUT http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Speckled tea mug",
    "description": "Speckled matte stoneware mug",
    "tags": ["drinkware", "stoneware"],
    "ownerId": 1
  }'

# PATCH updates only non-null fields; explicit null leaves the stored field unchanged
curl -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Updated mug description",
    "name": null
  }'
```

A ready-to-import Postman collection is provided at [`postman/Independent-Makers-Marketplace-Lab02.postman_collection.json`](postman/Independent-Makers-Marketplace-Lab02.postman_collection.json).

## DTO & Persistence Design Decisions

- **Separate DTOs per operation:** Java `record` classes named `<Entity>CreateRequest`, `<Entity>ReplaceRequest`, `<Entity>PatchRequest`, and `<Entity>Response` keep request and response contracts explicit and prevent JPA entities from leaking out of the service layer.
- **`PATCH` explicit `null` policy:** Both omitted fields and explicit `null` values in `PATCH` requests are treated as **leave unchanged** (no-op for that field). Non-null values are validated and applied. To clear `description`, send `""`; to clear `categories`/`tags`, send `[]`.
- **Generated IDs preserved:** Request DTOs never accept an `id` field, and `PUT`/`PATCH` always mutate and save the persisted entity loaded by route ID.
- **Email normalization & uniqueness:** Contact emails are trimmed and lowercased (`Locale.ROOT`) before persistence, checked case-insensitively with `findByEmailIgnoreCase`, and guarded by a database unique constraint (`uk_seller_profiles_email`). `DataIntegrityViolationException` is also translated to `409 Conflict` to handle concurrent writes safely.
- **Tag normalization & JPQL search:** Tags/categories are trimmed and deduplicated case-insensitively before persistence, and sorted alphabetically (case-insensitive) in response DTOs for deterministic ordering. Custom JPQL queries (`findDistinctByTag`) use bound parameters (`:tag`), `LOWER(...) = LOWER(:tag)` for exact case-insensitive matching, and `DISTINCT` so each record appears once.
- **Owner relationship:** `Product` holds a unidirectional `@ManyToOne(fetch = FetchType.LAZY, optional = false)` reference named `owner` (`owner_id` FK), enabling `ProductRepository.findByOwner_Id(Long ownerId)`. `ProductService.findByOwnerId` checks `sellerProfileRepository.existsById(ownerId)` before querying listings so unknown owners return `404`.
- **`open-in-view=false`:** All DTO mapping happens inside `@Transactional` service methods so lazy `@ElementCollection` fields and the `owner` reference are cleanly resolved without open Hibernate sessions during view/JSON serialization.

## Lab 3 & Final Project Extensibility

Lab 02 intentionally excludes prices, inventory, carts, orders, authentication, pagination, and global exception handling as instructed by the Lab 02 brief. The codebase is structured so future labs plug in cleanly:

- **Validation & global errors:** Replace or complement `ServiceValidation` with Jakarta Bean Validation annotations on DTOs and add a single `@RestControllerAdvice` class — controllers and repository contracts do not need structural rewrites.
- **Pagination & filtering:** Add `Pageable` overloads in repositories/services alongside existing Lab 02 methods, and extend `Product` with `price`, `stockQuantity`, `status` (`DRAFT`, `PUBLISHED`, `ARCHIVED`), and `imageUrl`.
- **Security & ownership:** Introduce Spring Security + JWT auth linking authenticated users to `SellerProfile` / shopper accounts and enforcing role/ownership checks in services.
- **Cart, checkout & fulfilment:** Add `Cart`, `CartItem`, `Order`, `OrderItem`, and `Notification` modules alongside `SellerProfile` and `Product`, keeping existing routes and DTOs intact.
- **Database switching:** PostgreSQL dependency and `application-postgres.properties` are already wired; add Flyway/Liquibase migrations, `Dockerfile`, and CI workflow when packaging the final project.

## Verification Results

1. **Automated integration tests (`./mvnw -o test`):**
   - `SellerProfileApiIntegrationTest`: 3 passed, 0 failed, 0 errors
   - `ProductApiIntegrationTest`: 3 passed, 0 failed, 0 errors
   - Total: **6 tests run, 0 failures, 0 errors** (`BUILD SUCCESS`)
   - Verified: CRUD, mixed-case exact tag search, empty results (`[]`), `PUT` full replacement preserving IDs, `PATCH` partial updates with explicit `null` leaving existing fields unchanged, `by-owner` for existing seller (with and without listings) and unknown owner (`404`), duplicate email (`409` case-insensitive), and invalid inputs (`400`).
2. **Packaging (`./mvnw package -DskipTests`):**
   - Built executable Spring Boot JAR at `target/independent-makers-marketplace-0.0.1-SNAPSHOT.jar` (`BUILD SUCCESS`).
3. **Live restart-persistence check (file-backed H2):**
   - Created `Clay Studio` (`POST /api/profiles` -> `201`) and `Glazed tea mug` (`POST /api/listings` -> `201`).
   - Terminated the server and restarted against the same H2 file database.
   - Confirmed `GET /api/profiles` (`200`), `GET /api/listings` (`200`), `GET /api/profiles/search?tag=CeRaMiCs` (`200`), `GET /api/listings/search?tag=DrInKwArE` (`200`), and `GET /api/listings/by-owner/1` (`200`) all returned the persisted DTO records.
   - Confirmed duplicate email (`409`), unknown owner (`404`), blank search tag (`400`), and `PATCH` with explicit `null` (`200`, preserving unchanged fields).
