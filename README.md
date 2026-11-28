# CollegeDaddy

University-first marketplace and community platform for students.

## Stack
- React + TypeScript + Vite
- Java 21 + Spring Boot 3
- PostgreSQL + Flyway migrations
- Spring Security + stateless JWT authentication
- Docker Compose

## Run locally
```bash
docker compose up --build
```
Web: http://localhost:5173 · API: http://localhost:8080 · Health: http://localhost:8080/actuator/health

## Included
- University directory seeded with Demo University, IIT Delhi and BITS Pilani
- Student registration/login with university email-domain validation
- University-scoped marketplace listings and category filtering
- Campus feed posts and university announcements
- Tenant-aware SQL queries and composite tenant indexes
- Stateless API, password hashing, input validation, Flyway schema migration

## Scaling approach
This is intentionally a modular-monolith foundation, not premature microservices. All university-owned data includes `university_id`; authenticated write operations derive tenant scope from the student's verified JWT principal. Stateless API instances can scale horizontally. For larger traffic, add PgBouncer, read replicas, Redis for hot tenant-scoped reads, Kafka for async notifications/search indexing, object storage + CDN for media, and cursor pagination. Partition large write-heavy tables only after observing query plans and growth. Extract services when independent scaling or team ownership warrants the operational overhead.

The demo secrets in docker-compose are for local development only. Replace them and configure HTTPS, email verification, rate limiting, monitoring, backups, and production identity controls before launch.
