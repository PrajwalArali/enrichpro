package com.example.enrichpro.Repo;

import com.example.enrichpro.Entity.RetryJob;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RetryJobRepository
        extends JpaRepository<RetryJob, Long> {
}