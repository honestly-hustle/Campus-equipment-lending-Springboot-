# Campus Equipment Lending

A Spring Boot REST API for managing a directory of campus lending desks (`LendingDeskProfile`) and the physical equipment units each desk manages (`EquipmentItem`). Built for **Spring Boot / Lab 02**.

Each listing represents one physical unit and belongs to exactly one existing lending desk. Loan requests, availability by date, staff decisions, pickups, returns, authentication, pagination, and global error handling are intentionally outside the scope of Lab 02.

## Tech Stack

| Layer | Choice |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.2.0 (Web MVC, Data JPA, Validation) |
| Database (Runtime) | PostgreSQL |
| Database (Tests) | H2 (in-memory for API tests; temp file-backed DB for restart test) |
| Build Tool | Maven Wrapper (`mvnw` / `mvnw.cmd`) |

## Architecture

```text
Client  -->  Controller  -->  Service  -->  Repository  -->  PostgreSQL
             (DTOs only)      (mapping,     (Spring Data
                               rules, 404/   JPA + JPQL)
                               409 checks)
```

Base package: `edu.sst.campusequipmentlending`  
Entry point: `edu.sst.campusequipmentlending.CampusEquipmentLendingApplication`

### Data Model

- **`LendingDeskProfile`** (`lending_desk_profiles`): `id` (generated identity), `deskName`, `email` (unique, normalized to lowercase), `equipmentSummary`, and `categories` (`@ElementCollection` in `lending_desk_categories`).
- **`EquipmentItem`** (`equipment_items`): `id` (generated identity), `assetName`, `description`, `categories` (`@ElementCollection` in `equipment_item_categories`), and `owner` (`@ManyToOne(fetch = FetchType.LAZY, optional = false)` joined on `owner_id`).

### Required Repository Methods

- `LendingDeskProfileRepository.findByEmailIgnoreCase(String email)` — checks contact email uniqueness without regard to case.
- `LendingDeskProfileRepository.findDistinctByTag(String tag)` — bound-parameter JPQL matching a complete category case-insensitively and returning each profile once.
- `EquipmentItemRepository.findDistinctByTag(String tag)` — bound-parameter JPQL matching a complete category case-insensitively and returning each listing once.
- `EquipmentItemRepository.findByOwner_Id(Long ownerId)` — returns listings owned by the given desk (called only after confirming the profile exists via `existsById`).

## Setup and Database Instructions

### Prerequisites

- JDK 21
- PostgreSQL (running locally or reachable via JDBC URL)

### 1. Create the PostgreSQL Database

```powershell
psql -U postgres -c "CREATE DATABASE campus_equipment_lending;"
```

### 2. Configure Environment Variables

Copy `.env.example` to `.env` and set your PostgreSQL password (`.env` is gitignored):

```powershell
Copy-Item .env.example .env
```

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `DB_PASSWORD` | Yes | None | PostgreSQL password for `DB_USERNAME` |
| `DB_USERNAME` | No | `postgres` | PostgreSQL username |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/campus_equipment_lending` | JDBC connection URL |

### 3. Run the Application

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. Hibernate creates/updates tables automatically via `spring.jpa.hibernate.ddl-auto=update`, and records persist across restarts in PostgreSQL.

### 4. Run Automated Tests

```powershell
.\mvnw.cmd test
```

Tests run against isolated H2 databases (no running PostgreSQL instance or `.env` required).

## Endpoints

### LendingDeskProfile (`/api/profiles`)

| Method | Path | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` |

### EquipmentItem (`/api/listings`)

| Method | Path | Controller Method | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Error Status Codes

- `400 Bad Request`: validation failure, malformed JSON, non-numeric ID, blank/missing search `tag`, NUL character, or control-only text.
- `404 Not Found`: unknown profile/listing ID, or unknown `ownerId` on listing create/replace/patch or `/api/listings/by-owner/{ownerId}`.
- `409 Conflict`: contact email already belongs to another profile (case-insensitive check plus immediate flush catching database unique-constraint races).
- Empty lists and searches with no matches return `200 OK` with `[]`.

## Endpoint Examples

### Create Lending Desk (`POST /api/profiles`)

Request:

```json
{
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "categories": ["media"]
}
```

Response (`201 Created`):

```json
{
  "id": 1,
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "categories": ["media"]
}
```

### Create Equipment Listing (`POST /api/listings`)

Request:

```json
{
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "categories": ["camera"],
  "ownerId": 1
}
```

Response (`201 Created`):

```json
{
  "id": 1,
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "categories": ["camera"],
  "ownerId": 1
}
```

### Lookup by Tag and by Owner

- `GET /api/profiles/search?tag=MeDiA` → returns `Media Lab Lending Desk` (`200 OK`).
- `GET /api/listings/search?tag=CAMERA` → returns `Camera CAM-014` (`200 OK`).
- `GET /api/listings/by-owner/1` → returns `[ { ...Camera CAM-014... } ]` (`200 OK`).
- `GET /api/listings/by-owner/999999` → `404 Not Found`.

### Partial Update (`PATCH /api/listings/1`)

Request:

```json
{
  "description": "Mirrorless camera kit with battery, bag and strap",
  "ownerId": null
}
```

Response (`200 OK`):

```json
{
  "id": 1,
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery, bag and strap",
  "categories": ["camera"],
  "ownerId": 1
}
```

## DTO Decisions

Separate Java 21 `record` DTOs live in `edu.sst.campusequipmentlending.dto`. JPA entities never cross the service boundary.

| DTO | Fields | Design Rationale |
| --- | --- | --- |
| `LendingDeskProfileCreateRequest` | `deskName`, `email`, `equipmentSummary`, `categories` (all required) | ID is database-generated and cannot be supplied by clients |
| `LendingDeskProfileReplaceRequest` | `deskName`, `email`, `equipmentSummary`, `categories` (all required) | `PUT` supplies the full editable state; ID comes from the path |
| `LendingDeskProfilePatchRequest` | `deskName`, `email`, `equipmentSummary`, `categories` (all optional) | Only supplied fields are changed |
| `LendingDeskProfileResponse` | `id`, `deskName`, `email`, `equipmentSummary`, `categories` | Returns sorted, normalized categories |
| `EquipmentItemCreateRequest` | `assetName`, `description`, `categories`, `ownerId` (all required) | Requires an existing owning profile ID |
| `EquipmentItemReplaceRequest` | `assetName`, `description`, `categories`, `ownerId` (all required) | `PUT` replaces full state and allows reassigning to another existing desk |
| `EquipmentItemPatchRequest` | `assetName`, `description`, `categories`, `ownerId` (all optional) | Only supplied fields are changed |
| `EquipmentItemResponse` | `id`, `assetName`, `description`, `categories`, `ownerId` | Exposes flat `ownerId` instead of nesting the owning entity |

### Normalization and Validation Rules

- Emails are trimmed and stored in lowercase so both application checks and the unique constraint ignore case.
- Categories are trimmed, lowercased, and deduplicated before persistence, then returned sorted alphabetically.
- Text inputs reject `NUL` (`\0`) characters (which PostgreSQL cannot store) and blank/control-only strings, while allowing normal multiline content such as `\n`.
- List and search responses are sorted deterministically by `id` ascending.

### Explicit `null` Handling in `PATCH`

In both `LendingDeskProfilePatchRequest` and `EquipmentItemPatchRequest`, an explicit `null` is treated identically to omitting the field: **the existing stored value is preserved**. Because every stored field is non-nullable and required, `PATCH` does not clear fields to `null`. Sending a blank string (e.g., `"   "`), an invalid email, or an empty `categories` array (`[]`) returns `400 Bad Request`.

## Verification Checklist & Request Collections

- Postman v2.1 collection: [postman/campus-equipment-lending.postman_collection.json](postman/campus-equipment-lending.postman_collection.json) (24 requests covering CRUD, mixed-case search, partial-tag/no-match, owner lookups, explicit `null` PATCH, validation failures, missing records/owners, and duplicate emails).
- VS Code REST Client file: [requests/lab02.http](requests/lab02.http).

### Automated Verification Results

Executed on **2026-12-22** with Java `21.0.8` and Spring Boot `4.2.0` (`.\mvnw.cmd test` → **11 tests run, 0 failures, 0 errors, BUILD SUCCESS**):

| Test Suite / Check | Status |
| --- | --- |
| `CampusEquipmentLendingApplicationTests#sampleWalkthroughReturnsDtoFieldsOnly` | Pass |
| `CampusEquipmentLendingApplicationTests#searchMatchesCompleteTagCaseInsensitivelyAndDeduplicates` | Pass |
| `CampusEquipmentLendingApplicationTests#ownerLookupDistinguishesEmptyDeskFromUnknownOwner` | Pass |
| `CampusEquipmentLendingApplicationTests#replaceUpdatesFullEditableStateAndPreservesId` | Pass |
| `CampusEquipmentLendingApplicationTests#patchChangesOnlySuppliedFieldsAndIgnoresExplicitNull` | Pass |
| `CampusEquipmentLendingApplicationTests#invalidInputAndControlCharactersReturn400` | Pass |
| `CampusEquipmentLendingApplicationTests#missingRecordOrOwnerReturns404` | Pass |
| `CampusEquipmentLendingApplicationTests#duplicateEmailIsRejectedCaseInsensitivelyWith409` | Pass |
| `CampusEquipmentLendingApplicationTests#concurrentDuplicateEmailCreatesAllowExactlyOneWinner` | Pass |
| `CampusEquipmentLendingApplicationTests#emptyListsReturnEmptyArray` | Pass |
| `PersistenceRestartTests#recordsSurviveApplicationRestart` (temp file-backed H2, full context restart) | Pass |

> **Note:** PostgreSQL is not installed in the verification environment where tests were run. Before submitting, run the app locally against PostgreSQL (see Setup above) and run [postman/campus-equipment-lending.postman_collection.json](postman/campus-equipment-lending.postman_collection.json) or [requests/lab02.http](requests/lab02.http) against `http://localhost:8080`, then restart the server and confirm records persist.

## Submission Checklist

1. Initialize/verify your Git repository and ensure `.env` is **not** committed.
2. Push your final code to GitHub and verify the instructor has access.
3. Run `git rev-parse HEAD` to get the full commit hash and confirm it is pushed on GitHub.
4. Submit your full name, SST email address, SST roll number, repository URL, and full commit hash in the Lab 02 submission form.
