# URL Shortener

A minimal Spring Boot service that creates short links, stores mappings in PostgreSQL, and redirects a short code to its original HTTP or HTTPS URL.

The companion frontend is available in the [URL Shortener Portal repository](https://github.com/walterkivindu/urlshortnerportal).

## Project structure

```mermaid
flowchart TD
    A[UrlshortnerApplication] --> B[UrlController]
    B --> C[ShortUrlService]
    C --> D[ShortCodeGenerator]
    C --> E[ShortUrlRepository]
    E --> F[(PostgreSQL)]
    H[Flyway migration] --> F
    B --> G[ApiExceptionHandler]
    I[OpenApiConfig and controller annotations] --> J[Generated OpenAPI documentation]
```

```text
src/
├── main/
│   ├── java/com/example/urlshortner/
│   │   ├── UrlshortnerApplication.java   # Spring Boot entry point
│   │   ├── config/
│   │   │   └── OpenApiConfig.java        # OpenAPI metadata
│   │   ├── security/                      # HTTP Basic and bootstrap authentication
│   │   ├── user/                          # Database-backed administrator accounts
│   │   └── url/
│   │       ├── UrlController.java        # HTTP endpoints and redirects
│   │       ├── ShortUrlService.java      # URL validation and business logic
│   │       ├── ShortUrlRepository.java   # Spring Data JPA repository
│   │       ├── ShortUrl.java             # JPA entity
│   │       └── ...                       # DTOs, errors, code generator
│   └── resources/
│       ├── application.yaml               # PostgreSQL, Flyway, and Swagger configuration
│       └── db/migration/                  # Versioned Flyway SQL migrations
└── test/                                  # Service and MVC tests
```

## Business process

```mermaid
sequenceDiagram
    participant Client
    participant API as URL Shortener API
    participant DB as PostgreSQL

    Client->>API: POST /api/urls {"url":"https://example.com"}
    API->>API: Validate HTTP/HTTPS URL
    API->>API: Generate unique 7-character code
    API->>DB: Save code and original URL
    DB-->>API: Saved mapping
    API-->>Client: 201 Created + short URL

    Client->>API: GET /abc1234
    API->>DB: Find mapping by short code
    DB-->>API: Original URL
    API-->>Client: 302 Found + Location header
```

## Dependencies

| Dependency | Purpose |
| --- | --- |
| Spring Boot | Application runtime and configuration |
| Spring Web MVC | REST endpoints and HTTP redirects |
| Spring Data JPA | Repository-based persistence |
| Spring Security | HTTP Basic authentication and authorization |
| PostgreSQL JDBC driver | PostgreSQL database connectivity |
| Flyway | Versioned database schema migrations and legacy-schema baselining |
| Springdoc OpenAPI | Java-generated OpenAPI documents and Swagger UI |
| Spring Validation | Request validation |
| JUnit, Mockito, MockMvc | Unit and web-layer tests |

## Prerequisites and configuration

- Java 25 (the project uses a Java 25 Gradle toolchain)
- PostgreSQL running locally or accessible over the network

The application reads these environment variables. Local defaults are provided for convenience.

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/urlshortner` | JDBC connection URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `postgres` | Database password |
| `BOOTSTRAP_ADMIN_USERNAME` | `bootstrap-admin` | Temporary administrator username, available only before a real user exists |
| `BOOTSTRAP_ADMIN_PASSWORD` | `changeit` | Temporary administrator password; override outside local development |
| `JWT_SECRET_BASE64` | none | Required Base64-encoded signing key for access tokens; use at least 32 random bytes |
| `JWT_EXPIRATION_MINUTES` | `60` | Access-token lifetime in minutes |

Create the local database before starting the service:

```sql
CREATE DATABASE urlshortner;
```

Flyway owns the schema. It baselines an existing pre-Flyway URL-shortener database at version 1, then applies `V2__create_users.sql` to create administrator accounts. New databases run `V1__create_short_urls.sql` followed by V2. Hibernate validates the migrated schema rather than creating or updating it.

## Authentication and first administrator

The redirect route, `GET /{shortCode}`, is public. Swagger UI (`/api/docs`), OpenAPI documents, and `POST /api/auth/login` are also public so clients can discover the API and obtain an access token. Other application endpoints require authentication.

Set a Base64-encoded JWT signing key before starting the application. This command generates a suitable key for the current PowerShell session:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($bytes)
```

On an empty `app_users` table, log in with the bootstrap credentials to obtain an access token:

```http
POST /api/auth/login HTTP/1.1
Host: localhost:8095
Content-Type: application/json

{
  "username": "bootstrap-admin",
  "password": "changeit"
}
```

The response includes `accessToken`, `tokenType`, and `expiresAt`. In Swagger UI, click **Authorize**, paste only the `accessToken` value into the `bearerAuth` field, then call protected endpoints. Swagger automatically adds the `Authorization: Bearer <token>` header.

Use that token to create the first administrator:

```http
POST /api/users HTTP/1.1
Host: localhost:8095
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "username": "admin",
  "password": "use-a-strong-password"
}
```

The password must be 12–128 characters and is stored using BCrypt. As soon as any real user exists, the bootstrap credentials are disabled; log in as a database-backed administrator thereafter. Set both `BOOTSTRAP_ADMIN_PASSWORD` and `JWT_SECRET_BASE64` before deploying.

## User administration

Administrator tokens can manage and inspect user profiles. Password hashes are never returned by these endpoints.

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/users` | Create an administrator account |
| `GET` | `/api/users` | List user IDs, usernames, roles, and creation times |
| `GET` | `/api/users/{username}` | Get one user's non-sensitive profile |

For example, after authorizing Swagger with an administrator token, call `GET /api/users` to list accounts or `GET /api/users/admin` to inspect the `admin` account.

## Basic commands

### Java and Gradle

```powershell
# Verify Java
java --version

# Run all tests
.\gradlew.bat test

# Start the application
.\gradlew.bat bootRun
```

Set PostgreSQL credentials for the current PowerShell session when the defaults do not apply:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/urlshortner"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "replace-with-your-password"
$env:JWT_SECRET_BASE64 = "replace-with-a-base64-encoded-32-byte-secret"
.\gradlew.bat bootRun
```

Set a non-default bootstrap password before starting a shared environment:

```powershell
$env:BOOTSTRAP_ADMIN_USERNAME = "bootstrap-admin"
$env:BOOTSTRAP_ADMIN_PASSWORD = "replace-with-a-strong-secret"
.\gradlew.bat bootRun
```

### Git

```powershell
# Check changes
git status

# Add the GitHub remote once
git remote add origin https://github.com/walterkivindu/urlshortner.git

# Find the current branch, then commit and publish it
git branch --show-current
git add .
git commit -m "Add URL shortener service"
git push -u origin <branch-name>
```

## URLs

With the application running locally on the configured port (`8095`):

| Resource | URL |
| --- | --- |
| Service | `http://localhost:8095` |
| Swagger UI | `http://localhost:8095/api/swagger-ui/index.html` |
| Swagger UI shortcut | `http://localhost:8095/api/docs` (redirects to Swagger UI) |
| OpenAPI JSON | `http://localhost:8095/api/openapi` |
| OpenAPI YAML | `http://localhost:8095/api/openapi.yaml` |

## Sample requests and responses

Protected API requests require a bearer token. Log in through `POST /api/auth/login`, then use its `accessToken` in the examples below.

### Create a short URL

```http
POST /api/urls HTTP/1.1
Host: localhost:8095
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "url": "https://example.com/articles/getting-started"
}
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8095/abc1234
Content-Type: application/json

{
  "shortCode": "abc1234",
  "originalUrl": "https://example.com/articles/getting-started",
  "shortUrl": "http://localhost:8095/abc1234",
  "createdAt": "2026-12-01T10:00:00Z"
}
```

### Read mapping metadata

```http
GET /api/urls/abc1234 HTTP/1.1
Host: localhost:8095
Authorization: Bearer <accessToken>
```

```json
{
  "shortCode": "abc1234",
  "originalUrl": "https://example.com/articles/getting-started",
  "shortUrl": "http://localhost:8095/abc1234",
  "createdAt": "2026-12-01T10:00:00Z"
}
```

### Redirect to the original URL

```http
GET /abc1234 HTTP/1.1
Host: localhost:8095
```

```http
HTTP/1.1 302 Found
Location: https://example.com/articles/getting-started
```

## Errors

All application errors return JSON using this structure:

```json
{
  "timestamp": "2026-12-01T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "URL must be an absolute HTTP or HTTPS URL: ftp://example.com/file"
}
```

| Status | Error | When it occurs | Example message |
| --- | --- | --- | --- |
| `400` | `Bad Request` | The request body is invalid, blank, malformed, or uses a non-HTTP(S) URL | `URL must be an absolute HTTP or HTTPS URL: ftp://example.com/file` |
| `404` | `Not Found` | No mapping exists for the supplied code | `No URL exists for short code: missing` |

Swagger UI and the OpenAPI JSON/YAML documents are generated from the Java configuration and endpoint annotations. Use the [OpenAPI YAML document](http://localhost:8095/api/openapi.yaml) for tooling.

The generated OpenAPI server uses the request host and port, so it adapts when the service is deployed behind a different hostname, port, or reverse proxy.
