# CodeRank API

Base URL:

```text
http://localhost:8080
```

## Authentication

### Register

`POST /api/auth/register`

```json
{
  "username": "student1",
  "password": "StrongPass123"
}
```

### Login

`POST /api/auth/login`

```json
{
  "username": "student1",
  "password": "StrongPass123"
}
```

Response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInMinutes": 120
}
```

Send protected requests with:

```http
Authorization: Bearer <token>
```

## Execute Code

`POST /api/execute`

```json
{
  "language": "PYTHON",
  "sourceCode": "print('hello')",
  "stdin": "",
  "timeoutSeconds": 5
}
```

Supported languages:

- `PYTHON`
- `JAVA`
- `JAVASCRIPT`
- `CPP`

Response:

```json
{
  "submissionId": 1,
  "language": "PYTHON",
  "status": "SUCCESS",
  "stdout": "hello\n",
  "stderr": "",
  "exitCode": 0,
  "executionTimeMs": 400,
  "memoryLimit": "128m",
  "createdAt": "2026-05-11T10:30:00Z"
}
```

## Submissions

### List submissions

`GET /api/submissions?page=0&size=20`

Returns a pageable list for the authenticated user.

### Get submission

`GET /api/submissions/{id}`

Returns one submission if it belongs to the authenticated user.

## Error Format

```json
{
  "timestamp": "2026-05-11T10:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/execute",
  "validationErrors": {
    "sourceCode": "must not be blank"
  }
}
```

Common status codes:

- `400` invalid input
- `401` missing or invalid token
- `404` submission not found
- `429` execution rate limit exceeded
- `503` execution queue unavailable or full
