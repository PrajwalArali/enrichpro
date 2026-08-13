package com.example.enrichpro.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "provider_keys")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProviderKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Example:
     * LUSHA
     * APOLLO
     * HUNTER
     */
    @Column(nullable = false)
    private String provider;

    /**
     * Actual API key
     */
    @Column(nullable = false, unique = true, length = 500)
    private String apiKey;

    /**
     * Remaining provider credits
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer remainingCredits = 0;

    /**
     * Priority for rotation
     * Lower number = higher priority
     *
     * IMPORTANT:
     * NO DEFAULT VALUE
     * Service auto assigns this.
     */
    @Column(nullable = false)
    private Integer priority;

    /**
     * Whether key is active
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    /**
     * Consecutive failure count
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer failureCount = 0;

    /**
     * Last used timestamp
     */
    private LocalDateTime lastUsed;

    /**
     * Last successful API call
     */
    private LocalDateTime lastSuccessAt;

    /**
     * Last failed API call
     */
    private LocalDateTime lastFailureAt;

    /**
     * Current key status
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private KeyStatus status = KeyStatus.ACTIVE;

    /**
     * Record creation timestamp
     */
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Record update timestamp
     */
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {

        LocalDateTime now =
                LocalDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;

        /*
         * Default active state
         */
        if (
                this.active == null
        ) {

            this.active = true;
        }

        /*
         * Default credits
         */
        if (
                this.remainingCredits == null
        ) {

            this.remainingCredits = 0;
        }

        /*
         * Default failure count
         */
        if (
                this.failureCount == null
        ) {

            this.failureCount = 0;
        }

        /*
         * Default status
         */
        if (
                this.status == null
        ) {

            this.status =
                    KeyStatus.ACTIVE;
        }
    }

    @PreUpdate
    public void preUpdate() {

        this.updatedAt =
                LocalDateTime.now();
    }
}