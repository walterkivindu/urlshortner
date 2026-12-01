# URL Shortener

A minimal Spring Boot service that creates short links, stores mappings in PostgreSQL, and redirects a short code to its original HTTP or HTTPS URL.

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
| PostgreSQL JDBC driver | PostgreSQL database connectivity |
| Flyway PostgreSQL | Versioned database schema migrations |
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

Create the local database before starting the service:

```sql
CREATE DATABASE urlshortner;
```

Flyway runs `db/migration/V1__create_short_urls.sql` when the application starts. Hibernate is configured to validate that migrated schema rather than create or update it.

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

### Create a short URL

```http
POST /api/urls HTTP/1.1
Host: localhost:8095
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
