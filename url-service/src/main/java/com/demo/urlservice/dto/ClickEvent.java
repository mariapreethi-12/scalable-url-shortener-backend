package com.demo.urlservice.dto;

import java.time.Instant;

public record ClickEvent(
        String shortCode,
        Instant clickedAt,
        String userAgent,
        String ipAddress
) {
}
