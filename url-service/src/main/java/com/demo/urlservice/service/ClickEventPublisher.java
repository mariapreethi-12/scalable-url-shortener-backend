package com.demo.urlservice.service;

import com.demo.urlservice.dto.ClickEvent;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClickEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ClickEventPublisher.class);

    private final KafkaTemplate<String, ClickEvent> kafkaTemplate;
    private final String topic;

    public ClickEventPublisher(
            KafkaTemplate<String, ClickEvent> kafkaTemplate,
            @Value("${app.kafka.click-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(String shortCode, String userAgent, String ipAddress) {
        ClickEvent event = new ClickEvent(shortCode, Instant.now(), userAgent, ipAddress);
        kafkaTemplate.send(topic, shortCode, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("click_event_publish_failed shortCode={} reason={}", shortCode, ex.getMessage());
                    } else {
                        log.debug("click_event_published shortCode={} topic={}", shortCode, topic);
                    }
                });
    }
}
