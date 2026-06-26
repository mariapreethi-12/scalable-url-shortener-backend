package com.demo.analyticsconsumer.repository;

import com.demo.analyticsconsumer.entity.UrlAnalytics;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface UrlAnalyticsRepository extends JpaRepository<UrlAnalytics, String> {

    @Modifying
    @Transactional
    @Query(value = """
            insert into url_analytics (short_code, click_count, last_clicked_at)
            values (:shortCode, 1, :clickedAt)
            on conflict (short_code)
            do update set
                click_count = url_analytics.click_count + 1,
                last_clicked_at = greatest(url_analytics.last_clicked_at, excluded.last_clicked_at)
            """, nativeQuery = true)
    void incrementClickCount(@Param("shortCode") String shortCode, @Param("clickedAt") Instant clickedAt);
}
