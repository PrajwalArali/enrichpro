package com.example.enrichpro.service;

import com.example.enrichpro.Entity.KeyStatus;
import com.example.enrichpro.Entity.ProviderKey;
import com.example.enrichpro.Repo.ProviderKeyRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProviderKeyService {

    private final ProviderKeyRepo providerKeyRepo;

    /**
     * Fetch highest priority ACTIVE provider key
     */
    @Transactional
    public ProviderKey getAvailableKey() {

        log.info(
                "Fetching available provider key"
        );

        return providerKeyRepo
                .findFirstByStatusAndActiveAndRemainingCreditsGreaterThanOrderByPriorityAsc(
                        KeyStatus.ACTIVE,
                        true,
                        0
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "No active provider keys available"
                        )
                );
    }

    /**
     * Decrement credits after successful API call
     */
    @Transactional
    public void decrementCredits(
            Long providerKeyId
    ) {

        ProviderKey providerKey =
                providerKeyRepo.findById(
                                providerKeyId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Provider key not found"
                                )
                        );

        /*
         * Reduce remaining credits
         */
        providerKey.setRemainingCredits(
                providerKey.getRemainingCredits() - 1
        );

        /*
         * Auto mark LOW_QUOTA if credits become low
         */
        if (
                providerKey.getRemainingCredits() <= 5
        ) {

            providerKey.setStatus(
                    KeyStatus.LOW_QUOTA
            );

            log.warn(
                    "Provider key {} moved to LOW_QUOTA",
                    providerKeyId
            );
        }

        providerKeyRepo.save(
                providerKey
        );

        log.info(
                "Credits decremented for ProviderKey ID: {} Remaining: {}",
                providerKeyId,
                providerKey.getRemainingCredits()
        );
    }

    /**
     * Mark invalid API key
     */
    @Transactional
    public void markCurrentKeyAsInvalid(
            ProviderKey providerKey
    ) {

        providerKey.setStatus(
                KeyStatus.DISABLED
        );

        providerKey.setActive(
                false
        );

        providerKeyRepo.save(
                providerKey
        );

        log.error(
                "Provider key {} marked as DISABLED",
                providerKey.getId()
        );
    }

    /**
     * Mark exhausted key
     */
    @Transactional
    public void markCurrentKeyAsExhausted(
            ProviderKey providerKey
    ) {

        providerKey.setStatus(
                KeyStatus.EXHAUSTED
        );

        providerKey.setActive(
                false
        );

        providerKeyRepo.save(
                providerKey
        );

        log.warn(
                "Provider key {} marked as EXHAUSTED",
                providerKey.getId()
        );
    }

    /**
     * Mark rate-limited key
     */
    @Transactional
    public void markCurrentKeyAsRateLimited(
            ProviderKey providerKey
    ) {

        providerKey.setStatus(
                KeyStatus.LOW_QUOTA
        );

        providerKeyRepo.save(
                providerKey
        );

        log.warn(
                "Provider key {} marked as LOW_QUOTA",
                providerKey.getId()
        );
    }

    /**
     * Auto assign next priority
     */
    public Integer getNextPriority() {

        Integer maxPriority =
                providerKeyRepo.findMaxPriority();

        return maxPriority + 1;
    }

    /**
     * Create new provider key with auto priority
     */
    @Transactional
    public ProviderKey createProviderKey(
            ProviderKey providerKey
    ) {

        /*
         * Auto assign priority
         */
        providerKey.setPriority(
                getNextPriority()
        );

        /*
         * Default values
         */
        providerKey.setStatus(
                KeyStatus.ACTIVE
        );

        providerKey.setActive(
                true
        );

        ProviderKey savedKey =
                providerKeyRepo.save(
                        providerKey
                );

        log.info(
                "New provider key created with priority: {}",
                savedKey.getPriority()
        );

        return savedKey;
    }

    /**
     * Get currently active provider key
     */
    @Transactional
    public ProviderKey getCurrentActiveKey() {

        log.info(
                "Fetching currently active provider key"
        );

        return providerKeyRepo
                .findFirstByStatusAndActiveAndRemainingCreditsGreaterThanOrderByPriorityAsc(
                        KeyStatus.ACTIVE,
                        true,
                        0
                )
                .orElse(null);
    }

    /**
     * Get all provider keys status
     */
    @Transactional(readOnly = true)
    public List<ProviderKey> getAllProviderKeysStatus() {

        log.info(
                "Fetching all provider keys status"
        );

        return providerKeyRepo.findAll();
    }

    /**
     * Reset all provider keys to ACTIVE. This will mark keys active=true,
     * status=ACTIVE and failureCount=0. It does NOT modify remainingCredits.
     * Intended for admin/operator use when you want to re-enable keys.
     */
    @Transactional
    public void resetAllKeysToActive() {
        log.info("Resetting all provider keys to ACTIVE");

        List<ProviderKey> keys = providerKeyRepo.findAll();

        LocalDateTime now = LocalDateTime.now();

        for (ProviderKey key : keys) {
            key.setActive(true);
            key.setStatus(KeyStatus.ACTIVE);
            key.setFailureCount(0);
            key.setUpdatedAt(now);
        }

        providerKeyRepo.saveAll(keys);

        log.info("All provider keys reset to ACTIVE. Count: {}", keys.size());
    }
}