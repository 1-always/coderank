# Architecture

CodeRank has four main layers:

1. API and authentication layer
2. Execution orchestration layer
3. Docker sandbox layer
4. Persistence and audit layer

## Request Flow

```text
Client
  -> Spring Security JWT filter
  -> Rate limit filter
  -> ExecuteController
  -> ExecutionService
  -> bounded executor queue
  -> DockerSandboxExecutor
  -> language-specific container
  -> PostgreSQL submission record
```

## Security Controls

The sandbox executor launches each submission in a new container with:

- no network access
- non-root user
- read-only container root filesystem
- memory limit
- CPU limit
- process limit
- dropped Linux capabilities
- no-new-privileges security option
- short timeout
- automatic container removal

Only the temporary submission directory is mounted into `/workspace`. It is deleted after execution.

## Queueing Model

`ExecutionService` owns a fixed-size `ThreadPoolExecutor`.

- `execution.max-concurrent-jobs` controls active workers.
- `execution.queue-capacity` controls waiting jobs.
- When the queue is full, the API returns `503 Service Unavailable`.

This prevents unlimited request fan-out from exhausting Docker, CPU, or memory resources.

## Persistence Model

`code_submissions` stores:

- user
- language
- source code
- standard input
- status
- stdout
- stderr
- exit code
- execution time
- memory limit
- timestamps

`app_users` stores registered users with BCrypt password hashes.

## Production Notes

Before production deployment:

- replace the development JWT secret
- restrict access to Docker socket or run the executor on isolated worker hosts
- move from Hibernate `ddl-auto=update` to versioned migrations
- send logs to a centralized log system
- add external metrics dashboards and alerts
- apply host-level container runtime hardening
