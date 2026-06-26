package com.demo.analyticsconsumer.dto;

import java.time.Instant;

public record ClickEvent(
        String shortCode,
        Instant clickedAt,
        String userAgent,
        String ipAddress
) {
}
