package com.demo.urlservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.demo.urlservice.dto.CreateUrlResponse;
import com.demo.urlservice.entity.UrlMapping;
import com.demo.urlservice.repository.UrlAnalyticsRepository;
import com.demo.urlservice.repository.UrlMappingRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock
    private UrlMappingRepository urlMappingRepository;

    @Mock
    private UrlAnalyticsRepository urlAnalyticsRepository;

    @Mock
    private ShortCodeGenerator shortCodeGenerator;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ClickEventPublisher clickEventPublisher;

    private UrlService urlService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        urlService = new UrlService(
                urlMappingRepository,
                urlAnalyticsRepository,
                shortCodeGenerator,
                redisTemplate,
                clickEventPublisher,
                "http://localhost:8080",
                Duration.ofMinutes(15)
        );
    }

    @Test
    void createsShortUrlAndCachesMapping() {
        when(shortCodeGenerator.generate()).thenReturn("abc123X");
        when(urlMappingRepository.existsByShortCode("abc123X")).thenReturn(false);
        when(urlMappingRepository.save(any(UrlMapping.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateUrlResponse response = urlService.createShortUrl("https://example.com/some/long/path");

        assertThat(response.shortCode()).isEqualTo("abc123X");
        assertThat(response.shortUrl()).isEqualTo("http://localhost:8080/r/abc123X");
        verify(valueOperations).set("url:abc123X", "https://example.com/some/long/path", Duration.ofMinutes(15));
    }

    @Test
    void resolvesFromRedisBeforeDatabase() {
        when(valueOperations.get("url:abc123X")).thenReturn("https://example.com/hot");

        String longUrl = urlService.resolveLongUrl("abc123X", "JUnit", "127.0.0.1");

        assertThat(longUrl).isEqualTo("https://example.com/hot");
        verify(urlMappingRepository, never()).findByShortCode(any());
        verify(clickEventPublisher).publish("abc123X", "JUnit", "127.0.0.1");
    }

    @Test
    void resolvesFromDatabaseAndWarmsCacheOnMiss() {
        when(valueOperations.get("url:cold123")).thenReturn(null);
        when(urlMappingRepository.findByShortCode("cold123"))
                .thenReturn(Optional.of(new UrlMapping("cold123", "https://example.com/cold")));

        String longUrl = urlService.resolveLongUrl("cold123", "JUnit", "127.0.0.1");

        assertThat(longUrl).isEqualTo("https://example.com/cold");
        verify(valueOperations).set(eq("url:cold123"), eq("https://example.com/cold"), eq(Duration.ofMinutes(15)));
        verify(clickEventPublisher).publish("cold123", "JUnit", "127.0.0.1");
    }
}
