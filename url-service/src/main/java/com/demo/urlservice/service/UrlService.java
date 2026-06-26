package com.demo.urlservice.service;

import com.demo.urlservice.dto.CreateUrlResponse;
import com.demo.urlservice.dto.UrlAnalyticsResponse;
import com.demo.urlservice.entity.UrlAnalytics;
import com.demo.urlservice.entity.UrlMapping;
import com.demo.urlservice.repository.UrlAnalyticsRepository;
import com.demo.urlservice.repository.UrlMappingRepository;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UrlService {

    private static final Logger log = LoggerFactory.getLogger(UrlService.class);
    private static final int MAX_CODE_ATTEMPTS = 8;

    private final UrlMappingRepository urlMappingRepository;
    private final UrlAnalyticsRepository urlAnalyticsRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final StringRedisTemplate redisTemplate;
    private final ClickEventPublisher clickEventPublisher;
    private final String publicBaseUrl;
    private final Duration cacheTtl;

    public UrlService(
            UrlMappingRepository urlMappingRepository,
            UrlAnalyticsRepository urlAnalyticsRepository,
            ShortCodeGenerator shortCodeGenerator,
            StringRedisTemplate redisTemplate,
            ClickEventPublisher clickEventPublisher,
            @Value("${app.public-base-url}") String publicBaseUrl,
            @Value("${app.redis.url-cache-ttl}") Duration cacheTtl
    ) {
        this.urlMappingRepository = urlMappingRepository;
        this.urlAnalyticsRepository = urlAnalyticsRepository;
        this.shortCodeGenerator = shortCodeGenerator;
        this.redisTemplate = redisTemplate;
        this.clickEventPublisher = clickEventPublisher;
        this.publicBaseUrl = publicBaseUrl;
        this.cacheTtl = cacheTtl;
    }

    @Transactional
    public CreateUrlResponse createShortUrl(String longUrl) {
        for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
            String shortCode = shortCodeGenerator.generate();
            if (urlMappingRepository.existsByShortCode(shortCode)) {
                continue;
            }

            try {
                UrlMapping saved = urlMappingRepository.save(new UrlMapping(shortCode, longUrl));
                cacheLongUrl(saved.getShortCode(), saved.getLongUrl());
                log.info("url_created shortCode={}", saved.getShortCode());
                return new CreateUrlResponse(saved.getShortCode(), publicBaseUrl + "/r/" + saved.getShortCode());
            } catch (DataIntegrityViolationException ex) {
                // Another request may have inserted the same random code between exists and save.
                log.info("short_code_collision shortCode={} attempt={}", shortCode, attempt);
            }
        }
        throw new IllegalStateException("Unable to allocate a unique short code");
    }

    @Transactional(readOnly = true)
    public String resolveLongUrl(String shortCode, String userAgent, String ipAddress) {
        String cacheKey = cacheKey(shortCode);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("url_cache_hit shortCode={}", shortCode);
            clickEventPublisher.publish(shortCode, userAgent, ipAddress);
            return cached;
        }

        UrlMapping mapping = urlMappingRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));
        cacheLongUrl(shortCode, mapping.getLongUrl());
        log.debug("url_cache_miss shortCode={}", shortCode);
        clickEventPublisher.publish(shortCode, userAgent, ipAddress);
        return mapping.getLongUrl();
    }

    @Transactional(readOnly = true)
    public UrlAnalyticsResponse getAnalytics(String shortCode) {
        UrlMapping mapping = urlMappingRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));
        Optional<UrlAnalytics> analytics = urlAnalyticsRepository.findById(shortCode);
        return new UrlAnalyticsResponse(
                shortCode,
                mapping.getLongUrl(),
                analytics.map(UrlAnalytics::getClickCount).orElse(0L),
                mapping.getCreatedAt(),
                analytics.map(UrlAnalytics::getLastClickedAt).orElse(null)
        );
    }

    private void cacheLongUrl(String shortCode, String longUrl) {
        redisTemplate.opsForValue().set(cacheKey(shortCode), longUrl, cacheTtl);
    }

    private String cacheKey(String shortCode) {
        return "url:" + shortCode;
    }
}
