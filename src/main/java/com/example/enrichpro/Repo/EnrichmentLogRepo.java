package com.example.enrichpro.Repo;

import com.example.enrichpro.Entity.EnrichmentLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrichmentLogRepo
        extends JpaRepository<EnrichmentLog, Long> {
}