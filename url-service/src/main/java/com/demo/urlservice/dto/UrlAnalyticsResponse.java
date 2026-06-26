package com.demo.urlservice.dto;

import java.time.Instant;

public record UrlAnalyticsResponse(
        String shortCode,
        String longUrl,
        long clickCount,
        Instant createdAt,
        Instant lastClickedAt
) {
}
