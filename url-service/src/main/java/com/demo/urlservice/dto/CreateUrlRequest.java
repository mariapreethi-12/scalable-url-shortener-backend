package com.demo.urlservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CreateUrlRequest(
        @NotBlank
        @Size(max = 2048)
        @URL(regexp = "^https?://.*", message = "must be a valid HTTP or HTTPS URL")
        String longUrl
) {
}
