# Tradeoffs

## Redis Caching

Redis is used for hot redirect lookups because redirects are read-heavy and latency-sensitive. A 15-minute TTL keeps popular links warm while naturally evicting unused mappings.

Tradeoff: cache misses still hit PostgreSQL. At larger scale, add prewarming for viral links, Redis Cluster, and read replicas for PostgreSQL.

## PostgreSQL Source Of Truth

PostgreSQL stores URL metadata and analytics aggregates. It gives strong durability, unique indexes, and simple operational visibility.

Tradeoff: a single relational primary can become a bottleneck. Scaling options include read replicas, table partitioning, sharding by short-code hash, and moving analytics detail events to an OLAP store.

## Kafka Async Analytics

Click events are published to Kafka after redirect lookup. The redirect path does not wait for analytics writes, which keeps user-facing latency low.

Tradeoff: analytics are eventually consistent. If Kafka is unavailable, this demo logs publish failures. A stricter production design could use a transactional outbox table and a relay worker.

## Rate Limiting

The create endpoint uses a Redis fixed-window counter per client IP. This is simple, fast, and works across multiple `url-service` instances.

Tradeoff: fixed windows allow boundary bursts. A production gateway may use token bucket, sliding window, user identity, API keys, or abuse signals.

## Scaling Bottlenecks

Likely bottlenecks:

- PostgreSQL writes for URL creation and analytics upserts.
- Redis memory if very high cardinality links are cached.
- Kafka partitions if click volume grows beyond one topic's throughput.
- Short-code collision probability if code length is too short for traffic.

Scaling moves:

- Increase short-code length or use Snowflake-style IDs encoded as Base62.
- Partition Kafka by `shortCode`.
- Batch analytics updates in the consumer.
- Add PostgreSQL read replicas and sharding.
- Put a CDN or edge redirect layer in front of the service.
