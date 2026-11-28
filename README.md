# CollegeDaddy — Modular Architecture

University-first student marketplace and campus social network.

## Stack

- React 18 + TypeScript + Vite + React Router
- Java 21 + Spring Boot 3
- PostgreSQL + Flyway
- Spring Security + JWT + BCrypt
- Docker Compose

## Run

```bash
docker compose up --build
```

Frontend: http://localhost:5173 · API: http://localhost:8080

## Frontend structure

```
frontend/src/
  api/http.ts                 # Shared typed HTTP client
  auth/AuthContext.tsx        # Authentication state and token lifecycle
  components/
    AppLayout.tsx             # Shared navigation shell
    PostCard.tsx              # Reusable feed post component
    ProtectedRoute.tsx        # Authentication and admin route guards
  pages/
    HomePage.tsx
    ProfilePage.tsx
    SettingsPage.tsx
    MessagesPage.tsx
    LoginPage.tsx
    SignupPage.tsx
    AdminPage.tsx
  App.tsx                     # URL route composition
  types.ts
```

### URL routes

- `/login`, `/signup`
- `/home`
- `/profile`
- `/settings`
- `/messages`
- `/admin` (ADMIN only)

React Router owns navigation and direct page URLs. Protected routes redirect anonymous users to `/login`, retaining the originally requested path for post-login redirect. Admin routes are separately guarded in the UI and all admin actions are independently authorized in backend services.

## Backend structure

```
backend/src/main/java/com/collegedaddy/
  config/SecurityConfig.java
  security/JwtAuthenticationFilter.java
  domain/CampusStudent.java
  controller/
    AuthController.java
    ProfileController.java
    FeedController.java
    SocialController.java
    MessageController.java
    SettingsController.java
    AdminController.java
    ApiExceptionHandler.java
  service/
    AuthService.java
    ProfileService.java
    FeedService.java
    SocialService.java
    MessageService.java
    SettingsService.java
    AdminService.java
    feed/
      FeedDistributionStrategy.java
      PushFanoutStrategy.java
      PullFanoutStrategy.java
      FeedStrategyFactory.java
  repository/
    UserRepository.java / JdbcUserRepository.java
    FeedRepository.java / JdbcFeedRepository.java
    SocialRepository.java / JdbcSocialRepository.java
    MessageRepository.java / JdbcMessageRepository.java
    AdminRepository.java / JdbcAdminRepository.java
```

## SOLID and patterns

- **Single Responsibility:** HTTP controllers only validate/translate HTTP; services own business use cases; repositories own SQL persistence.
- **Open/Closed:** feed distribution can gain new strategies without rewriting feed orchestration.
- **Liskov Substitution:** JDBC implementations satisfy repository/strategy contracts and can be replaced by alternate adapters.
- **Interface Segregation:** focused repositories split users, feed, social, messages and moderation.
- **Dependency Inversion:** services depend on repository interfaces, not JdbcTemplate or concrete adapters.
- **Repository pattern:** persistence is abstracted behind interfaces and JDBC adapters.
- **Strategy + Factory:** PushFanoutStrategy and PullFanoutStrategy are selected by FeedStrategyFactory using follower count.
- **Service Layer:** each domain has a dedicated application service.
- **DTO pattern:** request records isolate and validate HTTP input.
- **Dependency Injection:** Spring wires components through constructors.

## Feed scaling

FeedService delegates fanout behavior to the strategy selected by FeedStrategyFactory:

- up to 5,000 followers: push post IDs into followers' feed_inbox;
- above 5,000 followers: pull posts at read time and merge with inbox results.

The current push strategy writes synchronously inside the request transaction. For production-scale fanout, replace it with an outbox + Kafka worker, idempotent consumers, retries and backpressure. Feed cursors should eventually use the compound key (created_at, post_id).

## Database

V1 and V2 Flyway migrations define university tenants, student accounts, listings, posts, follow graph, feed inbox, likes, comments, conversations, members, direct messages, settings and moderation audit records.

## Security notes

- Public signup always creates STUDENT; it never accepts a role from the request.
- JWT filter reloads active account and role from PostgreSQL.
- Admin service verifies ADMIN before moderation operations.
- Conversation repository checks membership before reading or sending messages.
- Tenant checks apply to profile visibility, follows, social actions and messaging.
- Configure production secrets, university email verification, rate limits, CORS allowlists and HTTPS before deployment.

## Known next steps

Add integration tests, realtime WebSockets, durable async fanout, media/object storage, notification delivery, transactional conversation creation, cursor pagination with tie-breakers, search indexing, audit/reporting workflows, observability and load testing. The present code is a modular monolith foundation; it has not yet been certified by a CI build or production load test.
