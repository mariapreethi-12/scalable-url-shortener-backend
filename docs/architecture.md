# Architecture

## High-Level Design

The system is split into two Spring Boot services:

- `url-service`: synchronous REST API for creation, redirect, health, and analytics reads.
- `analytics-consumer`: asynchronous Kafka consumer that updates click aggregates.

```mermaid
sequenceDiagram
    participant C as Client
    participant U as url-service
    participant R as Redis
    participant P as PostgreSQL
    participant K as Kafka
    participant A as analytics-consumer

    C->>U: GET /r/{shortCode}
    U->>R: GET url:{shortCode}
    alt Cache hit
        R-->>U: longUrl
    else Cache miss
        U->>P: SELECT by short_code
        P-->>U: longUrl
        U->>R: SET url:{shortCode} TTL
    end
    U->>K: publish ClickEvent
    U-->>C: 302 Location: longUrl
    K->>A: ClickEvent
    A->>P: UPSERT url_analytics
```

## Responsibilities

`url-service` owns user-facing latency. It performs validation, code generation, collision handling, cache reads, cache warming, redirects, rate limiting, and Kafka publishing.

`analytics-consumer` owns click aggregation. It consumes `ClickEvent` messages and updates counts with an atomic PostgreSQL upsert.

## Data Flow

Create URL:

1. Validate `longUrl`.
2. Generate a Base62 short code.
3. Check for collisions.
4. Save metadata in PostgreSQL.
5. Warm Redis with the new mapping.
6. Return `shortCode` and `shortUrl`.

Redirect:

1. Try Redis key `url:{shortCode}`.
2. On miss, read PostgreSQL by indexed `short_code`.
3. Cache the mapping with TTL.
4. Publish Kafka click event asynchronously.
5. Return HTTP `302 Found`.

Analytics:

1. Read URL metadata from `url_mappings`.
2. Read aggregate click data from `url_analytics`.
3. Return combined metadata and click count.
