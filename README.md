# Independent Makers Marketplace

A Spring Boot REST API for discovering handmade goods and the independent makers behind them. Sellers manage shop profiles and product listings, and shoppers browse shops, search by category tags, and paginate through results.

## Tech Stack

- **Java 17**
- **Spring Boot 4.2.1** (Web MVC, Data JPA, Bean Validation, Security / OAuth2 Resource Server)
- **PostgreSQL**
- **Maven Wrapper** (`mvnw` / `mvnw.cmd`)

## Setup

### 1. Create the Database
```sql
CREATE DATABASE independent_makers_marketplace;
```

### 2. Configure the Database Password
`src/main/resources/application.properties` reads `DB_PASSWORD` from your environment or a local `.env` file via `spring.config.import=optional:file:.env[.properties]`.

Create `.env` in the project root (ignored by Git):
```env
DB_PASSWORD=your_postgres_password
```
Or export it in your shell:
```powershell
$env:DB_PASSWORD="your_postgres_password"
```

### 3. Run the Application
```powershell
# Windows
.\mvnw.cmd spring-boot:run
```
```bash
# macOS / Linux
./mvnw spring-boot:run
```
The API listens on `http://localhost:8081`. At startup, `src/main/resources/schema.sql` ensures a unique index on `upper(email)` in `seller_profiles` (if upgrading an existing database, resolve any case-insensitive duplicate emails first).

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/profiles` | Create a seller profile | `201`, `400`, `409` |
| `GET` | `/api/profiles` | List seller profiles (paginated) | `200`, `400` |
| `GET` | `/api/profiles/{id}` | Get a seller profile by ID | `200`, `400`, `404` |
| `PUT` | `/api/profiles/{id}` | Replace all editable fields | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | Partially update supplied fields | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag={tag}` | Exact case-insensitive tag search (paginated) | `200`, `400` |

### Product Listings (`/api/listings`)

| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/listings` | Create a listing under an existing seller | `201`, `400`, `404` |
| `GET` | `/api/listings` | List product listings (paginated) | `200`, `400` |
| `GET` | `/api/listings/{id}` | Get a listing by ID | `200`, `400`, `404` |
| `PUT` | `/api/listings/{id}` | Replace all editable fields | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | Partially update supplied fields | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag={tag}` | Exact case-insensitive tag search (paginated) | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | List listings for an existing seller (paginated) | `200`, `400`, `404` |

## Pagination

All collection routes accept `page` (default `0`, min `0`) and `size` (default `10`, range `1` to `100`), sort by `id` ascending, and filter in PostgreSQL before slicing.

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

- When `totalElements` is `0`, both `first` and `last` are `true`.
- An out-of-range page returns `200` with empty `content` and the real `totalElements` and `totalPages`.

## DTO Design Decisions

- **Layer separation:** Controllers accept request DTOs (`CreateRequest`, `ReplaceRequest`, `PatchRequest`) and return response DTOs (`SellerProfileResponse`, `ProductResponse`, and page wrappers). JPA entities stay inside the service and repository layers, and generated IDs cannot be overwritten.
- **`PATCH` uses classes instead of records:** `SellerProfilePatchRequest` and `ProductPatchRequest` use `@JsonSetter(nulls = Nulls.FAIL)` on setters so Jackson rejects explicit `null` values (`400`) while ignoring omitted keys.
- **Tags validated as `List`:** Incoming `categories`/`tags` stay in a `List` during validation so duplicate entries still count toward the 10-tag limit; the service converts valid lists into a `LinkedHashSet` before saving.
- **Dedicated page and error wrappers:** Collection responses use `SellerProfilePageResponse` / `ProductPageResponse`, keeping HTTP JSON fields independent of Spring Data internals. Errors use `ErrorResponse`.

## Validation and Update Rules

All string fields and tags are trimmed before length checks.

| Field | Rule |
| :--- | :--- |
| `shopName` / `name` | Required, nonblank, 2 to 100 characters |
| `email` | Required, valid format, up to 254 characters, unique (case-insensitive) |
| `description` | Required, nonblank, 5 to 1000 characters |
| `categories` / `tags` | Required array of 0 to 10 entries; each nonblank and 1 to 40 characters |
| `ownerId` | Required positive integer (`1.5` and quoted strings are rejected) |
| `id` / `ownerId` path params | Positive integer |
| `tag` search param | Required, nonblank, 1 to 40 characters after trimming |

- **`PUT`** replaces the full editable state while preserving the generated `id`.
- **`PATCH`** updates only supplied fields:
  - `{}` is a valid no-op.
  - Omitted fields remain unchanged.
  - Explicit `null` for any field returns `400`.
  - `[]` clears `categories` or `tags`.

## Error Format

All errors share a single JSON shape:

```json
{
  "status": 400,
  "message": "Invalid parameter",
  "path": "/api/listings",
  "errors": {
    "page": "must be greater than or equal to 0"
  }
}
```

- `400` for validation failures, invalid parameters, malformed JSON, missing bodies/params, and type mismatches.
- `404` for missing profiles, listings, or owners.
- `409` for duplicate seller contact emails (enforced by lookup and the PostgreSQL unique index).
- `405` / `415` preserve framework HTTP status codes and headers.
- `500` returns `"Internal server error"` with an empty `errors` object while logging the cause server-side.

## Sample Requests

```bash
# Create a seller profile
curl -X POST http://localhost:8081/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "description": "Makes ceramic kitchenware",
    "categories": ["ceramics"]
  }'

# Create a product listing
curl -X POST http://localhost:8081/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "tags": ["drinkware"],
    "ownerId": 1
  }'

# Paginated search and owner lookup
curl "http://localhost:8081/api/profiles/search?tag=CeRaMiCs&page=0&size=10"
curl "http://localhost:8081/api/listings/search?tag=DRINKWARE&page=0&size=10"
curl "http://localhost:8081/api/listings/by-owner/1?page=0&size=10"

# Partial update (omitted fields preserved) and clearing tags
curl -X PATCH http://localhost:8081/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"description": "Small-batch ceramic studio"}'

curl -X PATCH http://localhost:8081/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{"tags": []}'
```

## Request Checklist & Verification Results

Run the test suite (optionally point `SPRING_DATASOURCE_URL` at a separate empty PostgreSQL database):
```powershell
.\mvnw.cmd test
```
Latest run: `Tests run: 9, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).

| Scenario | Request | Expected & Observed Result |
| :--- | :--- | :--- |
| Create & retrieve profile | `POST /api/profiles`, `GET /api/profiles/{id}` | `201 Created`, `200 OK` with DTO fields |
| Create & retrieve listing | `POST /api/listings`, `GET /api/listings/{id}` | `201 Created`, `200 OK` with DTO fields and `ownerId` |
| Replace (`PUT`) | `PUT /api/profiles/{id}`, `PUT /api/listings/{id}` | `200 OK`, replaces full editable state, preserves `id` |
| Patch (`PATCH`) no-op / partial | `PATCH` with `{}`, or single field | `200 OK`, omitted fields preserved |
| Patch clear tags | `PATCH` with `{"categories": []}` / `{"tags": []}` | `200 OK`, clears stored tags |
| Patch explicit `null` | `PATCH` with `{"description": null}` / `{"categories": null}` | `400 Bad Request` with field error; row unchanged |
| Paginated collection routes | `GET /api/profiles`, `/api/profiles/search`, `/api/listings`, `/api/listings/search`, `/api/listings/by-owner/{ownerId}` | `200 OK`, sorted by `id` ascending with page metadata |
| Distinct mixed-case tag search | `GET /api/profiles/search?tag=  UnIqTaG  &page=1&size=1` | `200 OK`, exact case-insensitive match, counted once per record |
| Out-of-range page | `GET /api/profiles/search?tag=...&page=9&size=1` | `200 OK`, empty `content`, real `totalElements` and `totalPages` |
| Zero matches / empty owner | `GET /api/listings/search?tag=no-such-tag&page=9`, `GET /api/listings/by-owner/{id}` | `200 OK`, empty `content`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true` |
| Invalid DTO / boundaries | 1-char name, 1001-char description, 11 duplicate tags, blank fields | `400 Bad Request` with field details in `errors`; 1000-char description persisted |
| Invalid path / paging / search | `id=0`, `ownerId=0`, `page=-1`, `size=101`, `size=abc`, missing or 41-char `tag` | `400 Bad Request` with parameter name in `errors` |
| Malformed body / strict types | Broken JSON, missing body, `"ownerId": 1.5`, `"ownerId": "1"` | `400 Bad Request` |
| Missing resource / unknown owner | `GET /api/profiles/999999`, `GET /api/listings/by-owner/999999`, `POST /api/listings` with unknown `ownerId` | `404 Not Found` |
| Duplicate email | `POST /api/profiles` with existing email in different case | `409 Conflict` |
| Framework HTTP errors | `DELETE /api/listings/1`, `POST /api/listings` with `text/plain` | `405 Method Not Allowed`, `415 Unsupported Media Type` with `ErrorResponse` |
| Unexpected exception (`catchAll`) | Simulated service failure via mock | `500 Internal Server Error`, `"Internal server error"`, empty `errors`, cause logged server-side |
