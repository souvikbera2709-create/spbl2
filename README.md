# Independent Makers Marketplace

Spring Boot backend API for the **Independent Makers Marketplace** (extended for **Lab 03** on branch `lab-03`).  
Builds on the Lab 02 `SellerProfile` and `Product` modules by adding Jakarta Bean Validation, database-backed pagination, custom domain exceptions, and centralized error handling.

## Tech Stack

- **Java 21 target** (verified running on JDK 26.0.1 via Maven `--release 21`)
- **Spring Boot 4.2.1** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-h2console`)
- **Database:** File-backed **H2** by default so data survives restarts; **PostgreSQL** profile pre-configured (`application-postgres.properties`)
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
│   ├── SellerProfilePageResponse.java
│   ├── ProductCreateRequest.java
│   ├── ProductReplaceRequest.java
│   ├── ProductPatchRequest.java
│   ├── ProductResponse.java
│   ├── ProductPageResponse.java
│   └── ErrorResponse.java
├── entity/
│   ├── SellerProfile.java
│   └── Product.java
├── exception/
│   ├── SellerProfileNotFoundException.java
│   ├── ProductNotFoundException.java
│   ├── DuplicateSellerProfileEmailException.java
│   ├── InvalidRequestException.java
│   └── GlobalExceptionHandler.java
├── repository/
│   ├── SellerProfileRepository.java
│   └── ProductRepository.java
├── service/
│   ├── SellerProfileService.java
│   ├── ProductService.java
│   └── ServiceValidation.java
└── validation/
    ├── TrimmedSize.java
    ├── TrimmedSizeValidator.java
    ├── ValidSellerProfilePatch.java
    ├── SellerProfilePatchValidator.java
    ├── ValidProductPatch.java
    └── ProductPatchValidator.java
```

## Setup and Running

### Prerequisites

- Java 21+ (tested with JDK 26.0.1)
- No global Maven install needed — use `./mvnw` (macOS/Linux) or `mvnw.cmd` (Windows)

```bash
# On macOS, if java is not on PATH:
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home

# Run the application (file-backed H2 at ./data/independent_makers_marketplace)
./mvnw spring-boot:run

# Run automated tests (isolated in-memory H2)
./mvnw test
```

## Lab 03 Validation Rules

- **`shopName` / `name`:** Required, nonblank; **2 to 100** characters after trimming.
- **`email`:** Required, valid email format; at most **254** characters (stored trimmed & lowercased; unique in DB).
- **`description`:** Required, nonblank; **5 to 1000** characters after trimming.
- **`categories` / `tags`:** Array required; **0 to 10** tags, each nonblank and **1 to 40** characters after trimming.
- **`ownerId`:** Required on listing create/replace; positive integer.
- **Path & query params:** `id` and `ownerId` must be positive; `tag` is required on search routes (1 to 40 chars after trimming); `page` default `0` (min `0`); `size` default `10` (range `1` to `100`).
- **`PATCH` rules (updated from Lab 02):**
  - **Omitted fields** remain unchanged.
  - **Explicit `null`** for any field (`shopName`, `email`, `description`, `categories`, `name`, `tags`, `ownerId`) is **rejected with HTTP `400`** and a field-level entry in `errors`.
  - **`[]`** clears `categories` / `tags`.
  - **`{}`** is a valid no-op (`200 OK`, stored record unchanged).

## Endpoints & Pagination

All five collection routes return `SellerProfilePageResponse` or `ProductPageResponse`:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Results are paginated in the database via `Pageable`, sorted by generated `id` ascending, with accurate `DISTINCT` count queries for tag searches. Empty and out-of-range pages return `200 OK` with `content: []`, `first: true`, `last: true`, and accurate `totalElements`/`totalPages`.

| Method | Path | Method Name | Response DTO |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `SellerProfileResponse` (`201`) |
| `GET` | `/api/profiles?page=0&size=10` | `findAll` | `SellerProfilePageResponse` (`200`) |
| `GET` | `/api/profiles/{id}` | `findById` | `SellerProfileResponse` (`200`) |
| `PUT` | `/api/profiles/{id}` | `replace` | `SellerProfileResponse` (`200`) |
| `PATCH` | `/api/profiles/{id}` | `patch` | `SellerProfileResponse` (`200`) |
| `GET` | `/api/profiles/search?tag=ceramics&page=0&size=10` | `searchByTag` | `SellerProfilePageResponse` (`200`) |
| `POST` | `/api/listings` | `create` | `ProductResponse` (`201`) |
| `GET` | `/api/listings?page=0&size=10` | `findAll` | `ProductPageResponse` (`200`) |
| `GET` | `/api/listings/{id}` | `findById` | `ProductResponse` (`200`) |
| `PUT` | `/api/listings/{id}` | `replace` | `ProductResponse` (`200`) |
| `PATCH` | `/api/listings/{id}` | `patch` | `ProductResponse` (`200`) |
| `GET` | `/api/listings/search?tag=ceramics&page=0&size=10` | `searchByTag` | `ProductPageResponse` (`200`) |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `findByOwnerId` | `ProductPageResponse` (`200`; `404` if owner missing) |

## Centralized Error Handling

`GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ErrorResponse` JSON (`status`, `message`, `path`, `errors`):

| Handler Method | Exception(s) | HTTP Status |
| --- | --- | --- |
| `handleSellerProfileNotFound` | `SellerProfileNotFoundException` | `404` |
| `handleProductNotFound` | `ProductNotFoundException` | `404` |
| `handleDuplicateSellerProfileEmail` | `DuplicateSellerProfileEmailException` | `409` |
| `handleInvalidRequest` | `InvalidRequestException` | `400` |
| `handleBodyValidation` | `MethodArgumentNotValidException` | `400` |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` | `400` |
| `handleMalformedRequest` | Unreadable JSON, type mismatch, missing required param/path variable | `400` |
| `handleMethodNotSupported` | `HttpRequestMethodNotSupportedException` | `405` |
| `handleMediaTypeNotSupported` | `HttpMediaTypeNotSupportedException` | `415` |
| `handleMediaTypeNotAcceptable` | `HttpMediaTypeNotAcceptableException` | `406` |
| `handleNoResourceFound` | `NoResourceFoundException` | `404` |
| `handleResponseStatus` | `ResponseStatusException` | Preserved status |
| `catchAll` | `Exception` | `500` (`"Internal server error"`, `errors: {}`, cause logged server-side) |

## Postman Collection

Import [`postman/Independent-Makers-Marketplace-Lab03.postman_collection.json`](postman/Independent-Makers-Marketplace-Lab03.postman_collection.json) to test all Lab 03 endpoints, pagination, validation failures, `PATCH` rules, duplicate email (`409`), missing resources (`404`), malformed requests (`400`), `405`, and `415`. (The original Lab 02 collection is also preserved under `postman/`.)

## Verification Results

- **`./mvnw -o test`:** **7 tests run, 0 failures, 0 errors, 0 skipped** (`BUILD SUCCESS`)
  - `SellerProfileApiIntegrationTest`: 3/3 passed (pagination, `ceramics` tag search with distinct counts, empty & out-of-range pages with `first=true`/`last=true`, `PATCH` explicit `null` -> `400`, `[]` clears categories, omitted preserved, `{}` no-op, trimmed body validation, `409` duplicate email, `404` missing profile, invalid path/query params, malformed JSON, `405`/`415` preserved)
  - `ProductApiIntegrationTest`: 3/3 passed (all 3 paginated listing routes sorted by `id` ascending, `ceramics` tag search, unknown `ownerId` -> `404`, existing owner with 0 listings -> `200` empty page with `first=true`/`last=true`, out-of-range page -> `200` empty content with `first=true`/`last=true`, `PATCH` rules, validation & malformed type errors)
  - `GlobalExceptionHandlerCatchAllTest`: 1/1 passed (simulated unexpected `RuntimeException` returns HTTP `500`, `message: "Internal server error"`, `errors: {}`, cause logged server-side without leaking details)
