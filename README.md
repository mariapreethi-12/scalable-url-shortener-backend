# Scalable URL Shortener Backend

Production-style backend demo for a high-throughput URL shortener using Java Spring Boot, PostgreSQL, Redis, Kafka, and Docker Compose.

This project is intentionally system-design focused: PostgreSQL is the durable source of truth, Redis handles hot redirect lookups and rate limit counters, and Kafka decouples redirect latency from analytics writes.

## Architecture

```mermaid
flowchart LR
    Client["Client / Browser"] --> UrlService["url-service\nREST API"]
    UrlService -->|create + cache miss| Postgres[(PostgreSQL)]
    UrlService -->|hot lookup + rate limits| Redis[(Redis)]
    UrlService -->|async click event| Kafka[(Kafka topic: url-clicks)]
    Kafka --> Analytics["analytics-consumer"]
    Analytics -->|increment counts| Postgres
```

## Services

| Service | Responsibility |
| --- | --- |
| `url-service` | Create short URLs, redirect short codes, serve analytics, rate limit creates, publish click events |
| `analytics-consumer` | Consume Kafka click events and update aggregate analytics |
| PostgreSQL | Source of truth for URL metadata and analytics |
| Redis | TTL cache for short-code lookups and fixed-window rate limiting counters |
| Kafka | Async buffer for click events so redirects stay fast |

## Run Locally

Requirements: Docker and Docker Compose.

```bash
docker compose up --build
```

The API will be available at:

```text
http://localhost:8080
```

Health checks:

```bash
curl http://localhost:8080/health
curl http://localhost:8080/actuator/health
```

## API Examples

Create a short URL:

```bash
curl -i -X POST http://localhost:8080/api/urls \
  -H "Content-Type: application/json" \
  -d "{\"longUrl\":\"https://example.com/some/long/path\"}"
```

Example response:

```json
{
  "shortCode": "abc123X",
  "shortUrl": "http://localhost:8080/r/abc123X"
}
```

Redirect:

```bash
curl -i http://localhost:8080/r/abc123X
```

Analytics:

```bash
curl http://localhost:8080/api/urls/abc123X/analytics
```

Example response:

```json
{
  "shortCode": "abc123X",
  "longUrl": "https://example.com/some/long/path",
  "clickCount": 3,
  "createdAt": "2026-06-25T23:00:00Z",
  "lastClickedAt": "2026-06-25T23:01:00Z"
}
```

## Database Schema

`url_mappings`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `bigserial` | Primary key |
| `short_code` | `varchar(16)` | Unique, indexed |
| `long_url` | `varchar(2048)` | Original URL |
| `created_at` | `timestamp` | Creation time |

`url_analytics`

| Column | Type | Notes |
| --- | --- | --- |
| `short_code` | `varchar(16)` | Primary key |
| `click_count` | `bigint` | Aggregate clicks |
| `last_clicked_at` | `timestamp` | Most recent click |

## Caching Strategy

Redirect lookup order is Redis first, PostgreSQL second. Cache entries use the key shape `url:{shortCode}` with a 15-minute TTL by default. A miss loads from PostgreSQL and warms Redis before redirecting.

This keeps hot redirects fast while PostgreSQL remains the canonical store. Cache expiration avoids stale mappings if future features add edits, deletes, or abuse takedowns.

## Kafka Flow

1. `GET /r/{shortCode}` resolves the long URL.
2. `url-service` publishes a `ClickEvent` to Kafka topic `url-clicks` asynchronously.
3. Redirect response is not blocked on analytics persistence.
4. `analytics-consumer` consumes the event and upserts `url_analytics`.

## Rate Limiting

`POST /api/urls` is protected with Redis fixed-window counters keyed by client IP:

```text
rl:create:{ip}
```

Default limit: 20 create requests per minute. The demo fails open if Redis is unavailable, which protects availability for local development. A stricter production deployment may fail closed or use an API gateway.

## Tradeoffs

| Choice | Benefit | Tradeoff |
| --- | --- | --- |
| Random Base62 codes | Fast and compact | Requires collision detection |
| PostgreSQL source of truth | Strong consistency and simple querying | Redirect reads can bottleneck without cache |
| Redis TTL cache | Low latency for hot links | Cache misses still hit PostgreSQL |
| Kafka analytics | Redirect path stays fast | Analytics are eventually consistent |
| Fixed-window rate limit | Simple and Redis-friendly | Boundary bursts are possible |

More detail is in [docs/tradeoffs.md](docs/tradeoffs.md).

## Project Layout

```text
url-shortener-backend-demo/
  url-service/
  analytics-consumer/
  docs/
  docker-compose.yml
  README.md
```

## Tests

Run unit tests:

```bash
mvn test
```

Current coverage focuses on short-code generation, create flow, Redis-first redirect lookup, cache warming, and async click event publishing boundaries.
