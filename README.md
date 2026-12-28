# Campus Equipment Lending

A Spring Boot REST API for managing a directory of campus lending desks (`LendingDeskProfile`) and the physical equipment units each desk manages (`EquipmentItem`).

**Spring Boot / Lab 03** extends the Lab 02 API with:

- Jakarta Bean Validation on every request DTO, path variable and query parameter
- Database-level pagination on all five collection routes
- Custom exception classes
- A central `GlobalExceptionHandler` that returns one uniform JSON error body

All Lab 02 routes, controller method names, and single-record response DTOs are unchanged.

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
Client --> Controller --------> Service ---------------> Repository ------> PostgreSQL
           @Valid bodies         normalization,           Page<T> queries
           @Positive/@Min/@Max   InvalidRequestException,  (Pageable, ID asc)
           on path/query         404/409 exceptions,
                                 Page -> PageResponse DTO
                 \______ any exception ______> GlobalExceptionHandler --> ErrorResponse JSON
```

Base package: `edu.sst.campusequipmentlending`
Entry point: `edu.sst.campusequipmentlending.CampusEquipmentLendingApplication`

| Package | Contents |
| --- | --- |
| `controller` | `LendingDeskProfileController`, `EquipmentItemController`, opt-in `FaultSimulationController` |
| `dto` | Request/response records, `LendingDeskProfilePageResponse`, `EquipmentItemPageResponse`, `ErrorResponse` |
| `entity` | `LendingDeskProfile`, `EquipmentItem` |
| `repository` | Spring Data JPA repositories with paged queries |
| `service` | `LendingDeskProfileService`, `EquipmentItemService`, `InputRules`, `Paging` |
| `exception` | Custom exceptions plus `GlobalExceptionHandler` |
| `validation` | `@TrimmedLength`, `@NoExplicitNulls`, `PatchRequest` base class |
| `config` | `JsonStrictnessConfig` (rejects numbers and booleans sent for text fields) |

## Setup and Database Instructions

### Prerequisites

- JDK 21
- PostgreSQL (running locally or reachable through a JDBC URL)

### 1. Create the PostgreSQL Database

```powershell
psql -U postgres -c "CREATE DATABASE campus_equipment_lending;"
```

### 2. Configure Environment Variables

Copy `.env.example` to `.env` and set your PostgreSQL password. `.env` is gitignored.

```powershell
Copy-Item .env.example .env
```

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `DB_PASSWORD` | Yes | None | PostgreSQL password for `DB_USERNAME` |
| `DB_USERNAME` | No | `postgres` | PostgreSQL username |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/campus_equipment_lending` | JDBC connection URL |
| `APP_SIMULATE_ERRORS` | No | `false` | `true` exposes `GET /api/diagnostics/unexpected-error` for checking the safe 500 response by hand |

### 3. Run the Application

```powershell
.\mvnw.cmd spring-boot:run
```

To also run the manual 500 check:

```powershell
$env:APP_SIMULATE_ERRORS = "true"; .\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. Hibernate creates or updates tables through `spring.jpa.hibernate.ddl-auto=update`. The unique constraint `uk_lending_desk_email` on `lending_desk_profiles.email` enforces email uniqueness in the database.

### 4. Run Automated Tests

```powershell
.\mvnw.cmd test
```

The tests use isolated H2 databases, so you do not need a running PostgreSQL instance or a `.env` file.

## Endpoints

### LendingDeskProfile (`/api/profiles`) — `LendingDeskProfileController`

| HTTP / path | Java method | Validated | Success |
| --- | --- | --- | --- |
| `POST /api/profiles` | `create` | `@Valid LendingDeskProfileCreateRequest` | `201` |
| `GET /api/profiles?page&size` | `findAll` | page, size | `200` page |
| `GET /api/profiles/{id}` | `findById` | `@Positive id` | `200` |
| `PUT /api/profiles/{id}` | `replace` | `@Positive id` + `@Valid ReplaceRequest` | `200` |
| `PATCH /api/profiles/{id}` | `patch` | `@Positive id` + `@Valid PatchRequest` | `200` |
| `GET /api/profiles/search?tag&page&size` | `searchByTag` | tag, page, size | `200` page |

### EquipmentItem (`/api/listings`) — `EquipmentItemController`

| HTTP / path | Java method | Validated | Success |
| --- | --- | --- | --- |
| `POST /api/listings` | `create` | `@Valid EquipmentItemCreateRequest` | `201` |
| `GET /api/listings?page&size` | `findAll` | page, size | `200` page |
| `GET /api/listings/{id}` | `findById` | `@Positive id` | `200` |
| `PUT /api/listings/{id}` | `replace` | `@Positive id` + `@Valid ReplaceRequest` | `200` |
| `PATCH /api/listings/{id}` | `patch` | `@Positive id` + `@Valid PatchRequest` | `200` |
| `GET /api/listings/search?tag&page&size` | `searchByTag` | tag, page, size | `200` page |
| `GET /api/listings/by-owner/{ownerId}?page&size` | `findByOwnerId` | `@Positive ownerId`, page, size | `200` page |

## Validation Rules

The `spring-boot-starter-validation` starter is enabled. Every `POST`, `PUT` and `PATCH` body is annotated with `@Valid`.

Path variables and query parameters carry constraint annotations, such as `@Positive`, `@Min`, `@Max` and `@TrimmedLength`. Spring MVC's built-in method validation enforces them. All checks run before the service is called, so an invalid request never changes data.

| Data | Rule |
| --- | --- |
| `deskName`, `assetName` | Required, non-blank, 2–100 characters after trimming |
| `email` | Required, valid email format, at most 254 characters |
| `equipmentSummary`, `description` | Required, non-blank, 5–1000 characters after trimming |
| `categories` | Array required; 0–10 tags; each tag non-null, non-blank, 1–40 characters after trimming |
| `ownerId` (listing create/replace) | Required, positive integer |
| `{id}`, `{ownerId}` path variables | Positive integer |
| `page` | Default `0`, minimum `0` |
| `size` | Default `10`, range `1`–`100` |
| `tag` (search) | Required, non-blank, 1–40 characters after trimming |

`@TrimmedLength` is a custom constraint because `@Size` counts surrounding whitespace. For example, `" A "` is rejected as a desk name.

The service layer runs a second, defensive pass through `InputRules`. It rejects NUL characters, which PostgreSQL cannot store, and control-only text with `InvalidRequestException`. It also covers direct service calls. Text is trimmed before storage. Emails and tags are stored in lowercase, and tags are deduplicated.

### PATCH semantics

The PATCH DTOs are classes that extend `PatchRequest`. Jackson calls a setter only for properties that appear in the JSON body, which lets the API tell an omitted field apart from an explicit `null`.

| Body | Result |
| --- | --- |
| `{}` | Valid no-op (`200`, nothing changes) |
| Field omitted | Stored value preserved |
| `"deskName": null` (any field) | `400`, `errors.deskName = "must not be null"` (class-level `@NoExplicitNulls`) |
| `"categories": []` | Clears all tags |
| Supplied value | Validated with the same rules as create |

### Strict JSON types

Malformed JSON, a missing body, and wrong value types are all rejected with `400`. Examples of wrong types: `"ownerId": "abc"`, `"ownerId": 1.5`, `"ownerId": "5"`, `"deskName": 12345` and `"categories": "audio"`. The settings that do this are in `application.properties` and `JsonStrictnessConfig`.

## Pagination

Each collection route returns a page DTO with these JSON properties:

```json
{
  "content": [ { "id": 1, "assetName": "Camera CAM-014", "...": "..." } ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

- **Page DTOs:** `LendingDeskProfilePageResponse` wraps `LendingDeskProfileResponse`, and `EquipmentItemPageResponse` wraps `EquipmentItemResponse`.
- **Paging in the database:** each repository method takes a `Pageable` sorted by `id` ascending, so the filter runs before `LIMIT`/`OFFSET`:
  - `findAll(Pageable)` (inherited)
  - `findDistinctByTag(String, Pageable)`
  - `findByOwner_Id(Long, Pageable)`
- **Distinct tag counts:** the tag searches use an explicit `COUNT(DISTINCT id)` count query, so a listing that matches through several rows is still counted once.
- **Mapping:** the service maps the `Page<Entity>` to the page DTO. This happens in `findAll`, `searchByTag` and `findByOwnerId`.
- **No matches:** `content: []`, `totalElements: 0`, `totalPages: 0`, and `first` and `last` are both `true`, whatever `page` was requested.
- **Out-of-range page:** `200` with empty `content` and correct totals. This also holds for page numbers whose offset would overflow the driver.
- **Unknown owner:** a well-formed `ownerId` that does not exist returns `404` on `/by-owner/{ownerId}`, not an empty page.

## Error Handling

### Custom exceptions (`edu.sst.campusequipmentlending.exception`, all extend `RuntimeException`)

| Exception | Raised when | HTTP |
| --- | --- | --- |
| `LendingDeskProfileNotFoundException` | Profile ID or owner ID does not exist | 404 |
| `EquipmentItemNotFoundException` | Equipment item ID does not exist | 404 |
| `DuplicateLendingDeskProfileEmailException` | Email already belongs to another profile (case-insensitive). Raised by the pre-check, and also when a concurrent insert violates the `uk_lending_desk_email` constraint at `saveAndFlush` | 409 |
| `InvalidRequestException` | The service detects invalid data that reached it | 400 |

Every service method is `@Transactional`. Any exception rolls back the whole request, so failed requests leave stored data unchanged.

### `GlobalExceptionHandler` (`@RestControllerAdvice`)

| Method | Handles | HTTP |
| --- | --- | --- |
| `handleLendingDeskProfileNotFound` | `LendingDeskProfileNotFoundException` | 404 |
| `handleEquipmentItemNotFound` | `EquipmentItemNotFoundException` | 404 |
| `handleDuplicateLendingDeskProfileEmail` | `DuplicateLendingDeskProfileEmailException` | 409 |
| `handleInvalidRequest` | `InvalidRequestException` | 400 |
| `handleBodyValidation` | `MethodArgumentNotValidException` | 400 |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` | 400 |
| `handleMalformedRequest` | `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` | 400 |
| `handleFrameworkHttpError` | 405, 406, 415, unknown route (404), other Spring `ErrorResponse` exceptions. Keeps the original status and headers such as `Allow` | as thrown |
| `catchAll` | `Exception`. Logs the cause server-side and returns `"Internal server error"` with `errors: {}` | 500 |

Every error uses `edu.sst.campusequipmentlending.dto.ErrorResponse`:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/listings",
  "errors": {
    "assetName": "must be between 2 and 100 characters after trimming",
    "categories[1]": "tag must not be blank",
    "ownerId": "must be a positive integer"
  }
}
```

Errors that are not tied to a field use an empty `errors` object, as in this `404`:

```json
{ "status": 404, "message": "Lending desk profile with id 999999 was not found", "path": "/api/listings/by-owner/999999", "errors": {} }
```

## Verification

### Request collections

- **Postman v2.1:** [postman/campus-equipment-lending.postman_collection.json](postman/campus-equipment-lending.postman_collection.json) has 46 requests, each with test scripts. Run it with the Collection Runner. It is in two folders:
  1. **Valid requests and pagination:** Lab 02 CRUD, all five paginated routes, `tag=camera` search, empty and out-of-range pages, PATCH `{}` and `[]`.
  2. **Invalid, missing and malformed requests:**
     - invalid POST, PUT and PATCH bodies
     - invalid IDs and paging
     - missing or blank tags
     - malformed JSON and wrong types
     - 404, 409, 405 and 415 responses
     - the simulated 500, which needs `APP_SIMULATE_ERRORS=true`

  Emails use `{{$timestamp}}`, so you can run the collection again against the same database.
- **VS Code REST Client / IntelliJ HTTP:** [requests/lab03.http](requests/lab03.http).

### Automated tests

| Test | Covers |
| --- | --- |
| `sampleWalkthroughReturnsPagedDtos` | Lab 02 walkthrough, page DTO shape, unchanged single-record DTOs |
| `replaceUpdatesFullEditableStateAndPreservesId` | Valid PUT for both modules |
| `createAcceptsBoundaryValuesAndTrimsText` | 2/100/5/1000/40/254 boundaries, 10 tags, `[]` tags, trimming |
| `invalidProfileCreateReturnsFieldErrorsAndStoresNothing` | Field errors in `ErrorResponse`, no rows stored |
| `invalidTagsAreRejected` | More than 10 tags, blank, too-long and `null` tags with indexed keys |
| `invalidListingCreateAndPutReturn400AndLeaveDataUnchanged` | Missing or non-positive `ownerId`, partial PUT, data unchanged |
| `patchChangesOnlySuppliedFields` | Omitted fields preserved |
| `patchRejectsExplicitNullAndLeavesDataUnchanged` | Explicit `null` gives 400 and nothing is applied |
| `patchEmptyArrayClearsTagsAndEmptyBodyIsNoOp` | `[]` clears tags, `{}` is a no-op |
| `patchValidatesSuppliedValues` | Blank, invalid email, too short, `ownerId: 0` |
| `controlCharactersAreRejectedByServiceWithInvalidRequest` | NUL and control-only text give `InvalidRequestException` (400) |
| `invalidIdsReturn400WithParameterErrors` | IDs of 0 or below, non-numeric and overflowing IDs, ID and body errors together |
| `invalidPagingReturns400` | `page=-1`, `size=0`, `size=101`, `page=abc`, `size=1.5` on all five routes |
| `searchTagIsRequiredAndValidated` | Missing, blank, empty and 41-character tags; 40 characters after trimming passes |
| `searchMatchesCompleteTagCaseInsensitivelyWithDistinctTotals` | `camera` search, distinct results and counts, partial or no-match tags |
| `collectionsPaginateInIdOrderWithCorrectTotals` | 25 rows across pages, ID order, out-of-range and huge pages |
| `ownerLookupPaginatesAndDistinguishesEmptyDeskFromUnknownOwner` | Owner pages, empty desk returns 200, unknown owner returns 404 |
| `emptyCollectionsReturnEmptyPages` | `totalPages` 0, `first` and `last` both true |
| `listingSearchWithNoMatchesOnLaterPageIsFirstAndLast` | `/api/listings/search?tag=unknown&page=3`: 200, empty, `first` and `last` both true |
| `profileSearchWithNoMatchesOnLaterPageIsFirstAndLast` | `/api/profiles/search?tag=unknown&page=3`: 200, empty, `first` and `last` both true |
| `missingRecordOrOwnerReturns404` | 404 bodies, data unchanged |
| `duplicateEmailIsRejectedCaseInsensitivelyWith409` | 409 body, failed PATCH leaves the row unchanged |
| `concurrentDuplicateEmailCreatesAllowExactlyOneWinner` | Database constraint race translated to 409 |
| `malformedRequestsReturn400` | Bad JSON, empty or `null` body, wrong JSON types |
| `frameworkHttpErrorsKeepTheirStatus` | 405 with `Allow` header, 415, unknown route returns 404 |
| `catchAllReturnsSafe500` | Simulated exception gives a generic 500 without leaking details |
| `CatchAllHandlerTests` (2 tests) | `@MockitoBean` service throws unexpectedly and returns a safe 500 |
| `PersistenceRestartTests#recordsSurviveApplicationRestart` | Data survives a full context restart |

Result on **2026-12-29** with Java `21.0.8`, Spring Boot `4.2.0`: `.\mvnw.cmd test` → **29 tests, 0 failures, 0 errors, BUILD SUCCESS**.

> **Note:** PostgreSQL is not installed in the environment where the automated tests ran. Before you submit, start the app against PostgreSQL and run the Postman collection or `requests/lab03.http` against `http://localhost:8080`.

## Submission Checklist

1. Make sure `.env` is **not** committed.
2. Push the final code to GitHub.
3. Run `git rev-parse HEAD` to get the full commit hash, and confirm that commit is on GitHub.
4. Submit your full name, SST email, SST roll number, GitHub URL and the full commit hash in the Lab 03 submission form.
