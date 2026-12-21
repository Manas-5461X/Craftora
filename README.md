# Independent Makers Marketplace

A Spring Boot REST API for **Independent Makers Marketplace**, a storefront platform where independent makers manage shop profiles and handmade product listings, and customers browse products, manage carts, complete stock-safe checkouts, and track order fulfilment.

---

## About the Project

- **Seller Directory & Product Catalog:** Makers register shop profiles with unique contact emails and categories, and publish product listings linked to their seller profile with category tags, descriptions, pricing, stock, and photos.
- **Discovery:** Shoppers browse and search sellers and product listings by category/tag or price.
- **Cart & Stock-Safe Checkout:** Adding items to a cart does not reserve stock. At checkout, totals are computed from server-side prices and stock is validated atomically across every line—failed checkouts preserve the cart and leave stock unchanged, while successful checkouts clear purchased items without overselling.
- **Fulfilment & Order History:** Sellers mark orders as `Shipped` (triggering an in-app notification), while buyers view order status and preserved unit prices at checkout. Listings support `Draft`, `Published`, and `Archived` states while preserving historical orders.

---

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

### 2. Configure `src/main/resources/application.properties`
```properties
spring.application.name=Independent Makers Marketplace
spring.datasource.url=jdbc:postgresql://localhost:5432/independent_makers_marketplace
spring.datasource.username=postgres
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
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
The server starts on `http://localhost:8080`.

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
- **Explicit `null` Handling:** Both omitted fields and explicit `null` values in `PATCH` requests deserialize to `null` and leave the existing value unchanged; non-null blank strings or empty tag sets are rejected with `400 Bad Request`.

---

## Endpoint Examples & Verification Checklist

1. **Create a Seller Profile (`201 Created`):**
   ```bash
   curl -X POST http://localhost:8080/api/profiles \
     -H "Content-Type: application/json" \
     -d '{
       "shopName": "Clay Studio",
       "email": "clay@example.test",
       "description": "Makes ceramic kitchenware",
       "categories": ["ceramics"]
     }'
   ```

2. **Create a Product Listing (`201 Created`):**
   ```bash
   curl -X POST http://localhost:8080/api/listings \
     -H "Content-Type: application/json" \
     -d '{
       "name": "Glazed tea mug",
       "description": "Handmade blue stoneware mug",
       "tags": ["drinkware"],
       "ownerId": 1
     }'
   ```

3. **Verify Tag Search (Mixed Case) & Owner Lookup:**
   ```bash
   curl "http://localhost:8080/api/profiles/search?tag=CeRaMiCs"
   curl "http://localhost:8080/api/listings/search?tag=DRINKWARE"
   curl http://localhost:8080/api/listings/by-owner/1
   ```

4. **Verify Updates, Persistence & Error Cases:**
   - `PUT /api/profiles/1` replaces full editable state while keeping `id = 1`.
   - `PATCH /api/profiles/1` with `{"description": "Updated bio"}` updates only `description` and preserves `shopName`, `email`, and `categories`.
   - Restart the server and call `GET /api/profiles` and `GET /api/listings` to confirm records persist in PostgreSQL.
   - Confirm `400` on invalid input, `404` on missing record or unknown `ownerId` (including `/api/listings/by-owner/999`), `409` on duplicate email, and `200 []` on searches with no matches.
