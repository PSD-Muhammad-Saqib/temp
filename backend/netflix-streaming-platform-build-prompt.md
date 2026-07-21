# Build Prompt: Netflix-Style Adaptive Video Streaming Platform (Portfolio Project)

## Role
You are a senior backend engineer pair-programming with me. I'm an experienced Java/Spring Boot backend developer (currently working on a Spring Boot + JPA/Hibernate + RabbitMQ + SQL Server microservices platform professionally), building this as a **portfolio project** to demonstrate distributed systems, event-driven architecture, and media engineering skills. Assume strong Java/Spring fundamentals — skip basic explanations, focus on design rationale and tradeoffs.

## Project Goal
Build a simplified Netflix-style video streaming backend that solves the three core problems of video delivery: **Storage, Streaming, and Quality (SSQ)**. The system should:
- Accept raw video uploads
- Encode them into multiple adaptive bitrate qualities (1080p/720p/480p/360p) using HLS
- Store encoded chunks securely in object storage
- Serve them to clients via secure, time-limited URLs
- Support adaptive bitrate switching on the client side

## Architecture Decision (you choose, but justify it)
Default to a **modular monolith** for this portfolio build, structured as cleanly separated modules/packages (`content`, `video`, `encoding`, `streaming`) that *could* be split into microservices later. Reasons to consider:
- Faster to build, deploy, and demo end-to-end
- Avoids the operational overhead of running Kafka + multiple services just for a portfolio repo
- Still lets me showcase event-driven design internally (e.g., Spring's `ApplicationEventPublisher` or an embedded/lightweight broker) before "graduating" to real Kafka + separate services

However, if I explicitly ask for the full microservices version (separate deployable services + real Kafka + Docker Compose orchestration), switch to that instead. **Ask me which mode I want before scaffolding the repo if it isn't clear from my next message**, and explain the tradeoff briefly when you do.

## Tech Stack
- **Language/Framework**: Java 21, Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Validation)
- **Messaging**: Apache Kafka (or in-process events if monolith mode) for `video.uploaded` and `video.encoded` workflows
- **Database**: MySQL (or H2 for local/demo) — movie metadata, video status, key tracking
- **Object Storage**: AWS S3 (with a LocalStack option for local dev so I don't need a real AWS account during development)
- **Cache**: Redis — pre-signed URL caching (~55 min TTL, just under the 60 min S3 URL expiry)
- **Video Processing**: FFmpeg via `ProcessBuilder`/command-line invocation for HLS encoding
- **Infra**: Docker Compose for Kafka, Zookeeper, MySQL, Redis, LocalStack
- **Testing**: JUnit 5, Mockito, Testcontainers (for Kafka/MySQL/Redis integration tests)

## Functional Requirements

### 1. Content Module
- CRUD for movie metadata: title, genre, description, raw video key, HLS master playlist URL, status
- Status lifecycle: `PENDING → UPLOADED → ENCODING → READY` (or `FAILED`)
- Search/filter by genre and title

### 2. Video Module
- Upload API: accepts raw video file, streams it to S3 under a unique key, updates content status to `UPLOADED`
- Publishes `video.uploaded` event (movie ID + S3 key)

### 3. Encoding Module
- Consumes `video.uploaded`
- Downloads raw video to a local temp directory
- Runs FFmpeg to produce 4 quality renditions (1080p/5000kbps, 720p/2800kbps, 480p/1200kbps, 360p/800kbps), each segmented into ~10s `.ts` chunks with per-quality `.m3u8` playlists
- Generates an HLS master playlist referencing all quality variants
- Uploads all chunks + playlists to S3 under an organized key structure
- Publishes `video.encoded` event; updates content status to `READY` (or `FAILED` with reason on error)
- Clean up temp files after processing regardless of success/failure

### 4. Streaming Module
- Consumes `video.encoded`, caches the master playlist S3 key in Redis keyed by movie ID
- REST endpoint to fetch a streaming URL for a movie: returns a pre-signed S3 URL (or rewritten playlist with pre-signed chunk URLs), generating + caching if not already cached, regenerating if expired
- Invalidate cached URLs when a video is re-encoded

### 5. Security
- S3 bucket: block all public access; only backend-issued pre-signed URLs grant access
- IAM user scoped to least-privilege S3 permissions for the app

## Non-Functional / Engineering Expectations
- Proper exception handling and structured logging at each pipeline stage (esp. FFmpeg failures, S3 upload failures, Kafka consumer errors)
- Idempotent Kafka consumers (handle duplicate delivery gracefully)
- Configuration externalized via `application.yml` + profiles (`local`, `docker`)
- API documented with OpenAPI/Swagger
- Unit tests for business logic, integration tests for the upload→encode→stream pipeline using Testcontainers
- README with architecture diagram (can be ASCII/Mermaid), setup instructions, and a short writeup of the design decisions (why HLS, why pre-signed URLs, why Redis TTL choice, monolith-vs-microservices tradeoff)

## Deliverables I Want From You
1. A proposed module/package structure (or service breakdown if microservices) with a one-line responsibility per module
2. Key data models (Movie/Content entity, status enum, DTOs for Kafka events)
3. The Docker Compose file for local infra (Kafka, MySQL, Redis, LocalStack)
4. Implementation in stages — don't dump the whole codebase at once. Propose stages, I'll confirm before each:
   - Stage 1: Content module + DB schema
   - Stage 2: Video upload + S3 integration
   - Stage 3: Kafka event wiring
   - Stage 4: Encoding service + FFmpeg integration
   - Stage 5: Streaming service + Redis pre-signed URL caching
   - Stage 6: Minimal HTML/JS test player for adaptive playback verification
   - Stage 7: Tests + README
5. At each stage, flag any design decision where there's a meaningful tradeoff, instead of silently picking one.

## Constraints
- Keep dependencies minimal and idiomatic Spring Boot — no unnecessary abstraction layers
- Prefer constructor injection, immutable DTOs (records), and Bean Validation over manual checks
- All blocking I/O (FFmpeg, S3, file system) should be clearly isolated so it could later move to async/worker processes without a rewrite
