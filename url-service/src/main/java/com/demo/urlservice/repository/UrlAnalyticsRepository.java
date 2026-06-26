package com.demo.urlservice.repository;

import com.demo.urlservice.entity.UrlAnalytics;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UrlAnalyticsRepository extends JpaRepository<UrlAnalytics, String> {
}
