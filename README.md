# Independent Makers Marketplace

This Lab 2 Spring Boot API stores seller profiles and their handmade product listings in PostgreSQL. Each listing belongs to one seller. Users can create and update either resource, search by a complete category tag regardless of case, and retrieve a seller�s listings.

## Tech Stack

- **Java 17**
- **Spring Boot 4.2.1** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-security`, `spring-boot-starter-security-oauth2-resource-server`)
- **PostgreSQL** (`org.postgresql:postgresql`)
- **Maven Wrapper** (`mvnw` / `mvnw.cmd`)

---

## Setup & Database Instructions

### 1. Create the Database
Create a PostgreSQL database:
```sql
CREATE DATABASE independent_makers_marketplace;
```

### 2. Configure Database Password
`src/main/resources/application.properties` reads `DB_PASSWORD` from your environment or a local `.env` file (`spring.config.import=optional:file:.env[.properties]`).

Create `.env` in the project root (ignored by Git):
```env
DB_PASSWORD=your_postgres_password
```
Or set `DB_PASSWORD` in your shell before starting:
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
At startup, PostgreSQL creates a unique index on the uppercase contact email. When upgrading an existing database, any sellers already sharing a case-insensitive email need distinct addresses before the index can be created.

The server starts on `http://localhost:8081`.

---

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Path | Action | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/profiles` | Create a seller profile | `201`, `400`, `409` |
| `GET` | `/api/profiles` | List all seller profiles | `200` |
| `GET` | `/api/profiles/{id}` | Get a seller profile by ID | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | Replace full editable state | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | Partially update supplied fields | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag={tag}` | Search profiles by exact tag (case-insensitive) | `200`, `400` |

### Product Listings (`/api/listings`)

| Method | Path | Action | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/listings` | Create a listing under an existing seller | `201`, `400`, `404` |
| `GET` | `/api/listings` | List all product listings | `200` |
| `GET` | `/api/listings/{id}` | Get a product listing by ID | `200`, `404` |
| `PUT` | `/api/listings/{id}` | Replace full editable state | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | Partially update supplied fields | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag={tag}` | Search listings by exact tag (case-insensitive) | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | List products for an existing seller | `200`, `404` |

### Status Code Rules
- `201 Created` on resource creation, `200 OK` on reads and updates (empty arrays `[]` when no records match).
- `400 Bad Request` for invalid DTO fields or blank search parameters.
- `404 Not Found` for missing profiles, missing listings, or unknown `ownerId`.
- `409 Conflict` for duplicate seller contact emails (case-insensitive).

---

## DTO Decisions & Update Behavior

- **Separation of Layers:** Controllers accept request DTOs and return response DTOs (`SellerProfileCreateRequest`, `SellerProfileReplaceRequest`, `SellerProfilePatchRequest`, `SellerProfileResponse`, and matching `Product*` DTOs). JPA entities stay inside the service and repository layers, and generated IDs are preserved on updates.
- **`PUT` vs `PATCH`:** `PUT` replaces the full editable state of a record and validates all required fields. `PATCH` updates only the fields provided in the request while preserving all other fields.
- **Explicit `null` Handling:** Both omitted fields and explicit `null` values in `PATCH` requests deserialize to `null` and leave the existing value unchanged; blank names, emails, tag values, or empty tag sets are rejected with `400 Bad Request`.

---

## Endpoint Examples & Verification Checklist

1. **Sample Request — Create a Seller Profile (`201 Created`):**
   ```bash
   curl -X POST http://localhost:8081/api/profiles \
     -H "Content-Type: application/json" \
     -d '{
       "shopName": "Clay Studio",
       "email": "clay@example.test",
       "description": "Makes ceramic kitchenware",
       "categories": ["ceramics"]
     }'
   ```

2. **Sample Request — Create a Product Listing (`201 Created`):**
   ```bash
   curl -X POST http://localhost:8081/api/listings \
     -H "Content-Type: application/json" \
     -d '{
       "name": "Glazed tea mug",
       "description": "Handmade blue stoneware mug",
       "tags": ["drinkware"],
       "ownerId": 1
     }'
   ```

3. **Sample Request — Tag Search (Mixed Case) & Owner Lookup:**
   ```bash
   curl "http://localhost:8081/api/profiles/search?tag=CeRaMiCs"
   curl "http://localhost:8081/api/listings/search?tag=DRINKWARE"
   curl http://localhost:8081/api/listings/by-owner/1
   ```

## Request Checklist & Verification Results

Verified against the running application on `http://localhost:8081` (backed by PostgreSQL) using `curl`:

| Check | Request | Observed Result |
| :--- | :--- | :--- |
| Create seller profile | `POST /api/profiles` (`Clay Studio`) | `201 Created` (`{"id":4,"shopName":"Clay Studio","email":"clay@example.test",...}`) |
| Create product listing | `POST /api/listings` (`Glazed tea mug`, `ownerId: 4`) | `201 Created` (`{"id":3,"name":"Glazed tea mug","tags":["drinkware"],"ownerId":4}`) |
| List & retrieve profiles | `GET /api/profiles`, `GET /api/profiles/4` | `200 OK` with `SellerProfileResponse` DTO fields |
| Retrieve listing | `GET /api/listings/3` | `200 OK` with `ProductResponse` DTO fields |
| Profile tag search | `GET /api/profiles/search?tag=CeRaMiCs` | `200 OK` returning `Clay Studio` |
| Partial / missing tag search | `GET /api/profiles/search?tag=ceram` | `200 OK` returning `[]` |
| Listing tag search | `GET /api/listings/search?tag=DRINKWARE` | `200 OK` returning `Glazed tea mug` |
| Listings by existing owner | `GET /api/listings/by-owner/4` | `200 OK` returning `Glazed tea mug` |
| Listings by unknown owner | `GET /api/listings/by-owner/999` | `404 Not Found` (`Owner not found`) |
| Patch profile & explicit `null` | `PATCH /api/profiles/4` (`{"description":"Small-batch ceramic studio","shopName":null}`) | `200 OK`, updated `description`; `shopName`, `email`, and `categories` preserved |
| Replace listing (`PUT`) | `PUT /api/listings/3` | `200 OK`, replaced full editable state and preserved `id: 3` |
| Duplicate email | `POST /api/profiles` (`CLAY@example.test`) | `409 Conflict` (`Contact email is already in use`) |
| Invalid input | `POST /api/profiles` (`shopName: ""`, `email: "bad"`, `categories: []`) | `400 Bad Request` |
| Missing record | `GET /api/profiles/999` | `404 Not Found` (`Seller profile not found`) |

### PostgreSQL verification

Run `./mvnw clean package` on macOS or Linux, or `.\mvnw.cmd clean package` on Windows. Use a separate empty PostgreSQL database for tests by setting `SPRING_DATASOURCE_URL` to its JDBC URL and supplying the database password as described above.

- The clean build passed all four tests with zero failures, errors, or skips.
- For each of POST, PUT, and PATCH, eight simultaneous requests competed for the same contact email using mixed casing. One request succeeded and seven returned `409 Conflict`.
- After creating a listing, PUT replaced its editable state and PATCH updated its description. Following a restart of the packaged application, GET returned the same profiles and listing, including the updated fields, generated IDs, and owner association.
