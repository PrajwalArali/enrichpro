package com.example.enrichpro.Repo;

import com.example.enrichpro.Entity.KeyStatus;
import com.example.enrichpro.Entity.ProviderKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProviderKeyRepo
        extends JpaRepository<ProviderKey, Long> {

    /*
     * Fetch highest priority active key
     */
    Optional<ProviderKey>
    findFirstByStatusAndActiveAndRemainingCreditsGreaterThanOrderByPriorityAsc(
            KeyStatus status,
            Boolean active,
            Integer remainingCredits
    );

    /*
     * Fetch all active provider keys
     */
    List<ProviderKey> findByActiveTrue();

    /*
     * Get maximum priority value
     * Used for auto priority assignment
     */
    @Query(
            "SELECT COALESCE(MAX(p.priority), 0) " +
                    "FROM ProviderKey p"
    )
    Integer findMaxPriority();
}