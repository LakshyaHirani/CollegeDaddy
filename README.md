# CollegeDaddy

A university-first social network and marketplace for students.

## Stack
- React + TypeScript + Vite
- Java 21 + Spring Boot 3
- PostgreSQL + Flyway
- Spring Security + stateless JWT + BCrypt
- Docker Compose

## Run locally
```bash
docker compose up --build
```
Web: http://localhost:5173 · API: http://localhost:8080 · Health: http://localhost:8080/actuator/health

## Features in this iteration
- Login and signup with university email-domain validation
- Personalized scrolling home feed and campus search
- Hybrid feed fanout: push distribution for normal accounts, pull-on-read for accounts above 5,000 followers
- Profile viewing and editing (name, headline, bio, avatar URL)
- Follow/unfollow API
- Post creation, likes/unlikes and comments
- Direct conversations and messages, with membership authorization
- Privacy and notification settings
- ADMIN-only user listing, account suspension/reactivation and post removal
- Campus tenant isolation for profile discovery, follows, posts and messaging

## Feed architecture
On post creation, FeedService counts the author's followers. If the count is at or below 5,000, it writes a feed_inbox row for each follower in the same transaction (fanout-on-write). For larger accounts it marks the post PULL and does not enqueue thousands of inbox writes. Feed reads merge inbox rows, followed high-follower authors' PULL posts, and the current user's own posts, then sort newest first. This hybrid strategy controls write amplification while retaining a personalized feed.

For production, use a composite cursor (created_at + post_id), asynchronous/outbox-backed fanout workers, idempotent inbox inserts, backpressure, feed ranking, and per-user feed rebuilds. The current synchronous push path is a simple first implementation, not a claim of production scale.

## How social data is stored
- `community_posts`: author, campus, content, timestamps, like/comment counters and fanout mode.
- `user_follows`: directed follower -> followee graph, unique pair.
- `feed_inbox`: materialized per-user feed entries for PUSH posts.
- `post_likes`: one row per (post, user), preventing duplicate likes.
- `post_comments`: comment body, author, post and timestamp.
- `conversations`, `conversation_members`, `direct_messages`: direct messaging and membership ACL.
- `user_settings`: profile visibility, message privacy and notification preferences.
- `moderation_actions`: append-only audit trail of admin moderation actions.

Likes and comments are separate normalized records; counters on community_posts are denormalized for fast feed cards and updated in the same request transaction. Messages are persisted in direct_messages and only conversation members can read or send them.

## RBAC
- `STUDENT`: normal authenticated account.
- `ADMIN`: admin console and moderation endpoints.
- Signup always creates STUDENT. Never accept a role from the public signup payload.
- To promote a trusted account locally, update its role through a controlled database/admin provisioning process:
  `UPDATE students SET role='ADMIN' WHERE email='admin@your-campus-domain';`
- The API obtains the role from the database-backed JWT authentication principal. Admin endpoints additionally enforce ADMIN on the server. Suspended accounts are rejected by the JWT filter.

## Local seed data
- Demo University: `students.demo.edu`
- IIT Delhi: `iitd.ac.in`
- BITS Pilani: `pilani.bits-pilani.ac.in`

Use a university email on signup. Demo credentials/secrets in Docker Compose are for local development only.

## Production hardening still required
Configure secure secret management, HTTPS, email/OTP verification, rate limiting, abuse reporting, image/object storage, virus scanning, message delivery via WebSocket/SSE, outbox + Kafka fanout, database backups, observability and privacy/data-retention workflows. The current message UI uses REST polling-on-open, not realtime WebSockets. Image attachment UI is intentionally marked as coming soon because upload/storage is not implemented yet.
