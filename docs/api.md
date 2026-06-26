# API

Base URL:

```text
http://localhost:8080
```

## Create Short URL

```http
POST /api/urls
Content-Type: application/json
```

Request:

```json
{
  "longUrl": "https://example.com/some/long/path"
}
```

Curl:

```bash
curl -i -X POST http://localhost:8080/api/urls \
  -H "Content-Type: application/json" \
  -d "{\"longUrl\":\"https://example.com/some/long/path\"}"
```

Response:

```json
{
  "shortCode": "abc123X",
  "shortUrl": "http://localhost:8080/r/abc123X"
}
```

## Redirect

```http
GET /r/{shortCode}
```

Curl:

```bash
curl -i http://localhost:8080/r/abc123X
```

Response:

```http
HTTP/1.1 302 Found
Location: https://example.com/some/long/path
```

## Analytics

```http
GET /api/urls/{shortCode}/analytics
```

Curl:

```bash
curl http://localhost:8080/api/urls/abc123X/analytics
```

Response:

```json
{
  "shortCode": "abc123X",
  "longUrl": "https://example.com/some/long/path",
  "clickCount": 3,
  "createdAt": "2026-06-25T23:00:00Z",
  "lastClickedAt": "2026-06-25T23:01:00Z"
}
```

## Health

```bash
curl http://localhost:8080/health
curl http://localhost:8080/actuator/health
```
