  # CodeRank

CodeRank is a secure backend service for compiling and running code snippets through REST APIs. It supports Python, Java, JavaScript, and C++ by executing every submission inside a short-lived Docker container with network disabled, non-root users, read-only root filesystems, and strict CPU, memory, process, and timeout limits.

## Features

- JWT authentication with register and login APIs
- Per-user rate limiting for execution requests
- `POST /api/execute` endpoint for Python, Java, JavaScript, and C++
- Docker-based language sandboxes with no network access
- Configurable timeout, CPU, memory, and queue limits
- Thread pool and bounded queue for concurrent execution
- Structured responses for success, runtime errors, compilation errors, and timeouts
- PostgreSQL persistence for submissions and execution results
- Spring Boot Actuator health endpoint
- Docker Compose setup for PostgreSQL and sandbox images

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL
- Docker
- Maven

## Project Structure

```text
coderank/
+-- docker/
|   +-- cpp/Dockerfile
|   +-- java/Dockerfile
|   +-- javascript/Dockerfile
|   +-- python/Dockerfile
+-- src/
|   +-- main/java/com/coderank/...
|   +-- main/resources/application.yml
|   +-- test/java/com/coderank/...
+-- docker-compose.yml
+-- pom.xml
+-- README.md
```

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker Desktop or Docker Engine
- Git

Docker must be running before executing code. The Spring Boot app calls the local Docker CLI to create short-lived sandbox containers.

## Quick Start

Clone the repository and enter the project directory:

```bash
git clone <your-repo-url>
cd coderank
```

Start PostgreSQL and build sandbox images:

```bash
docker compose up -d postgres
docker compose build
```

Run the backend:

```bash
mvn spring-boot:run
```

The API will start at:

```text
http://localhost:8080
```

Health check:

```bash
curl http://localhost:8080/actuator/health
```

## Configuration

Default configuration lives in `src/main/resources/application.yml`.

Important environment variables:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/coderank` | PostgreSQL JDBC URL |
| `DB_USER` | `coderank` | PostgreSQL username |
| `DB_PASSWORD` | `coderank` | PostgreSQL password |
| `JWT_SECRET` | development secret | JWT signing secret |
| `JWT_EXPIRATION_MINUTES` | `120` | Token lifetime |
| `EXECUTION_TIMEOUT_SECONDS` | `5` | Default execution timeout |
| `EXECUTION_MAX_TIMEOUT_SECONDS` | `15` | Maximum accepted timeout |
| `EXECUTION_MAX_CONCURRENT_JOBS` | `4` | Worker thread count |
| `EXECUTION_QUEUE_CAPACITY` | `32` | Waiting job capacity |
| `SANDBOX_MEMORY` | `128m` | Container memory limit |
| `SANDBOX_CPUS` | `0.5` | Container CPU limit |

Use a strong `JWT_SECRET` in production. It should be at least 32 bytes.

## API Usage

### Register

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"student1","password":"StrongPass123"}'
```

### Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"student1","password":"StrongPass123"}'
```

Response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInMinutes": 120
}
```

Save the token:

```bash
TOKEN="<paste-token-here>"
```

### Execute Python

```bash
curl -X POST http://localhost:8080/api/execute \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"language":"PYTHON","sourceCode":"print(sum([1, 2, 3]))"}'
```

### Execute JavaScript

```bash
curl -X POST http://localhost:8080/api/execute \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"language":"JAVASCRIPT","sourceCode":"console.log(40 + 2);"}'
```

### Execute Java

```bash
curl -X POST http://localhost:8080/api/execute \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"language":"JAVA","sourceCode":"public class Main { public static void main(String[] args) { System.out.println(\"Hello Java\"); } }"}'
```

### Execute C++

```bash
curl -X POST http://localhost:8080/api/execute \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"language":"CPP","sourceCode":"#include <iostream>\nint main(){ std::cout << \"Hello C++\" << std::endl; }"}'
```

### List Your Submissions

```bash
curl http://localhost:8080/api/submissions \
  -H "Authorization: Bearer $TOKEN"
```

### Get One Submission

```bash
curl http://localhost:8080/api/submissions/1 \
  -H "Authorization: Bearer $TOKEN"
```

## Request Format

```json
{
  "language": "PYTHON",
  "sourceCode": "print('hello')",
  "stdin": "",
  "timeoutSeconds": 5
}
```

Supported `language` values:

- `PYTHON`
- `JAVA`
- `JAVASCRIPT`
- `CPP`

## Response Format

```json
{
  "submissionId": 1,
  "language": "PYTHON",
  "status": "SUCCESS",
  "stdout": "hello\n",
  "stderr": "",
  "exitCode": 0,
  "executionTimeMs": 412,
  "memoryLimit": "128m",
  "createdAt": "2026-05-11T10:30:00Z"
}
```

Possible statuses:

- `QUEUED`
- `RUNNING`
- `SUCCESS`
- `RUNTIME_ERROR`
- `COMPILATION_ERROR`
- `TIMEOUT`
- `REJECTED`
- `INTERNAL_ERROR`

## Security Model

Each execution is launched with:

- `--network none`
- `--read-only`
- `--user 10001:10001`
- `--memory 128m`
- `--cpus 0.5`
- `--pids-limit 64`
- `--cap-drop ALL`
- `--security-opt no-new-privileges`
- temporary writable mounts only for the submitted source and runtime temp space
- automatic container removal after execution

The service also limits request size, execution timeout, queue capacity, and per-user execution rate.

## Running Tests

```bash
mvn test
```

## Common Problems

### Docker command not found

Install Docker Desktop or Docker Engine and make sure `docker version` works in your terminal.

### PostgreSQL connection refused

Start the database:

```bash
docker compose up -d postgres
```

### Sandbox image not found

Build the language images:

```bash
docker compose build
```

### Request returns 429

The user has exceeded the configured execution rate limit. Wait for the rate-limit window to reset or adjust `security.rate-limit.*` in `application.yml`.

## Git Submission Checklist

```bash
git init
git add .
git commit -m "Build CodeRank secure execution backend"
git status
```
