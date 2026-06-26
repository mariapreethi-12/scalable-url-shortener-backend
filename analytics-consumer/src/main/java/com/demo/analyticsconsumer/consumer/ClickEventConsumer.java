package com.demo.analyticsconsumer.consumer;

import com.demo.analyticsconsumer.dto.ClickEvent;
import com.demo.analyticsconsumer.repository.UrlAnalyticsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ClickEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ClickEventConsumer.class);

    private final UrlAnalyticsRepository urlAnalyticsRepository;

    public ClickEventConsumer(UrlAnalyticsRepository urlAnalyticsRepository) {
        this.urlAnalyticsRepository = urlAnalyticsRepository;
    }

    @KafkaListener(topics = "${app.kafka.click-topic}", groupId = "analytics-consumer")
    public void consume(ClickEvent event) {
        urlAnalyticsRepository.incrementClickCount(event.shortCode(), event.clickedAt());
        log.info("click_event_consumed shortCode={} clickedAt={}", event.shortCode(), event.clickedAt());
    }
}
