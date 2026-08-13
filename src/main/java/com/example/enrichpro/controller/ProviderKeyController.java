package com.example.enrichpro.controller;

import com.example.enrichpro.dto.ProviderKeyDTO;
import com.example.enrichpro.Entity.KeyStatus;
import com.example.enrichpro.Entity.ProviderKey;
import com.example.enrichpro.Repo.ProviderKeyRepo;
import com.example.enrichpro.service.ProviderKeyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Slf4j
public class ProviderKeyController {

    private final ProviderKeyRepo providerKeyRepo;
    @Autowired
    ProviderKeyService providerKeyService;

    @PostMapping("/provider-key")
    public ResponseEntity<ProviderKey> createProviderKey(@RequestBody ProviderKeyDTO providerKeyDTO) {
        log.info("Received request to create provider key for provider: {}", providerKeyDTO.getProviderName());

        if (providerKeyDTO.getProviderName() == null || providerKeyDTO.getProviderName().trim().isEmpty()) {
            log.error("Provider name is null or empty");
            return ResponseEntity.badRequest().build();
        }

        if (providerKeyDTO.getApiKey() == null || providerKeyDTO.getApiKey().trim().isEmpty()) {
            log.error("API key is null or empty");
            return ResponseEntity.badRequest().build();
        }

        if (providerKeyDTO.getCreditsRemaining() == null || providerKeyDTO.getCreditsRemaining() < 0) {
            log.error("Credits remaining is null or negative");
            return ResponseEntity.badRequest().build();
        }

        try {
            ProviderKey providerKey = new ProviderKey();
            providerKey.setProvider(providerKeyDTO.getProviderName());
            providerKey.setApiKey(providerKeyDTO.getApiKey());

            if (providerKeyDTO.getCreditsRemaining() != null) {
                providerKey.setRemainingCredits(providerKeyDTO.getCreditsRemaining().intValue());
            } else {
                providerKey.setRemainingCredits(0);
            }

            if (providerKeyDTO.getPriority() != null) {
                log.debug("Priority value: {}", providerKeyDTO.getPriority());
            }

            providerKey.setStatus(KeyStatus.ACTIVE);
            providerKey.setActive(true);
            providerKey.setFailureCount(0);
            providerKey.setCreatedAt(LocalDateTime.now());
            providerKey.setUpdatedAt(LocalDateTime.now());

            ProviderKey savedProviderKey = providerKeyService.createProviderKey(providerKey);

            log.info("Provider key created successfully for provider: {} with ID: {}",
                    providerKeyDTO.getProviderName(), savedProviderKey.getId());

            return ResponseEntity.status(HttpStatus.CREATED).body(savedProviderKey);

        } catch (Exception e) {
            log.error("Error creating provider key for provider: {}", providerKeyDTO.getProviderName(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/provider-keys")
    public ResponseEntity<List<ProviderKey>> getAllProviderKeys() {
        try {
            log.info("Received request to fetch all provider keys");

            List<ProviderKey> providerKeys = providerKeyRepo.findAll();

            log.info("Retrieved {} provider keys from database", providerKeys.size());

            return ResponseEntity.ok(providerKeys);

        } catch (Exception e) {
            log.error("Error fetching provider keys", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/provider-keys/active")
    public ResponseEntity<List<ProviderKey>> getActiveProviderKeys() {
        try {
            log.info("Received request to fetch active provider keys");

            List<ProviderKey> activeProviderKeys = providerKeyRepo.findByActiveTrue();

            log.info("Retrieved {} active provider keys from database", activeProviderKeys.size());

            return ResponseEntity.ok(activeProviderKeys);

        } catch (Exception e) {
            log.error("Error fetching active provider keys", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/provider-keys/{id}")
    public ResponseEntity<ProviderKey> getProviderKeyById(@PathVariable Long id) {
        try {
            log.info("Received request to fetch provider key with ID: {}", id);

            if (id == null || id <= 0) {
                log.error("Invalid provider key ID: {}", id);
                return ResponseEntity.badRequest().build();
            }

            return providerKeyRepo.findById(id)
                    .map(providerKey -> {
                        log.info("Provider key found with ID: {}", id);
                        return ResponseEntity.ok(providerKey);
                    })
                    .orElseGet(() -> {
                        log.warn("Provider key not found with ID: {}", id);
                        return ResponseEntity.notFound().build();
                    });

        } catch (Exception e) {
            log.error("Error fetching provider key with ID: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/provider-key/{id}")
    public ResponseEntity<ProviderKey> updateProviderKey(@PathVariable Long id,
                                                         @RequestBody ProviderKeyDTO providerKeyDTO) {
        try {
            log.info("Received request to update provider key with ID: {}", id);

            if (id == null || id <= 0) {
                log.error("Invalid provider key ID: {}", id);
                return ResponseEntity.badRequest().build();
            }

            return providerKeyRepo.findById(id)
                    .map(existingKey -> {
                        if (providerKeyDTO.getProviderName() != null && !providerKeyDTO.getProviderName().trim().isEmpty()) {
                            existingKey.setProvider(providerKeyDTO.getProviderName());
                        }

                        if (providerKeyDTO.getApiKey() != null && !providerKeyDTO.getApiKey().trim().isEmpty()) {
                            existingKey.setApiKey(providerKeyDTO.getApiKey());
                        }

                        if (providerKeyDTO.getCreditsRemaining() != null && providerKeyDTO.getCreditsRemaining() >= 0) {
                            existingKey.setRemainingCredits(providerKeyDTO.getCreditsRemaining().intValue());
                        }


                        existingKey.setUpdatedAt(LocalDateTime.now());

                        ProviderKey updatedKey = providerKeyRepo.save(existingKey);
                        log.info("Provider key updated successfully with ID: {}", id);
                        return ResponseEntity.ok(updatedKey);
                    })
                    .orElseGet(() -> {
                        log.warn("Provider key not found with ID: {}", id);
                        return ResponseEntity.notFound().build();
                    });

        } catch (Exception e) {
            log.error("Error updating provider key with ID: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/provider-key/{id}")
    public ResponseEntity<Void> deleteProviderKey(@PathVariable Long id) {
        try {
            log.info("Received request to delete provider key with ID: {}", id);

            if (id == null || id <= 0) {
                log.error("Invalid provider key ID: {}", id);
                return ResponseEntity.badRequest().build();
            }

            if (providerKeyRepo.existsById(id)) {
                providerKeyRepo.deleteById(id);
                log.info("Provider key deleted successfully with ID: {}", id);
                return ResponseEntity.noContent().build();
            } else {
                log.warn("Provider key not found with ID: {}", id);
                return ResponseEntity.notFound().build();
            }

        } catch (Exception e) {
            log.error("Error deleting provider key with ID: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/provider-key/current-active")
    public ResponseEntity<?> getCurrentActiveKey() {
        try {
            log.info("Received request to fetch currently active provider key");

            ProviderKey currentActiveKey = providerKeyService.getCurrentActiveKey();

            if (currentActiveKey == null) {
                log.warn("No active provider key found");
                return ResponseEntity.ok(java.util.Map.of(
                        "message", "No active provider keys available",
                        "currentActiveKey", null
                ));
            }

            log.info("Current active provider key ID: {} with Priority: {} and Remaining Credits: {}",
                    currentActiveKey.getId(), currentActiveKey.getPriority(), currentActiveKey.getRemainingCredits());

            return ResponseEntity.ok(java.util.Map.of(
                    "message", "Current Active Provider Key",
                    "currentActiveKey", currentActiveKey
            ));

        } catch (Exception e) {
            log.error("Error fetching current active provider key", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/provider-keys/all-status")
    public ResponseEntity<?> getAllProviderKeysStatus() {
        try {
            log.info("Received request to fetch all provider keys status");

            List<ProviderKey> allKeys = providerKeyService.getAllProviderKeysStatus();

            if (allKeys.isEmpty()) {
                log.warn("No provider keys found in database");
                return ResponseEntity.ok(java.util.Map.of(
                        "message", "No provider keys found",
                        "keys", allKeys
                ));
            }

            log.info("Retrieved {} provider keys status", allKeys.size());

            return ResponseEntity.ok(java.util.Map.of(
                    "message", "All Provider Keys Status",
                    "totalKeys", allKeys.size(),
                    "keys", allKeys
            ));

        } catch (Exception e) {
            log.error("Error fetching all provider keys status", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/provider-keys/reset-active")
    public ResponseEntity<?> resetAllProviderKeysToActive() {
        try {
            log.info("Received request to reset all provider keys ```to ACTIVE");

            providerKeyService.resetAllKeysToActive();

            return ResponseEntity.ok(java.util.Map.of(
                    "message", "All provider keys reset to ACTIVE"
            ));

        } catch (Exception e) {
            log.error("Error resetting provider keys to ACTIVE", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
