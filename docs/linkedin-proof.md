# LinkedIn Project Summary

Built a production-style scalable URL shortener backend with Java Spring Boot, PostgreSQL, Redis, Kafka, and Docker Compose.

The system includes REST APIs for short URL creation, redirect resolution, and analytics; PostgreSQL metadata storage with indexed short codes; Redis caching for hot redirects and rate limiting; Kafka-based async click tracking; and a dedicated analytics consumer for aggregate click counts.

System-design highlights:

- Redis-first redirect path with PostgreSQL fallback.
- Kafka decoupling to keep redirects low latency.
- Collision-safe Base62 short-code generation.
- Redis-backed rate limiting for create requests.
- Docker Compose stack for local one-command execution.
- Clear documentation covering architecture, schema, API examples, caching, Kafka flow, and scaling tradeoffs.
