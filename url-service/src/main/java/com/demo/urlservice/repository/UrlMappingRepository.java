package com.demo.urlservice.repository;

import com.demo.urlservice.entity.UrlMapping;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    boolean existsByShortCode(String shortCode);

    Optional<UrlMapping> findByShortCode(String shortCode);
}
