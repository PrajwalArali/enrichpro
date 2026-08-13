package com.example.enrichpro.service;

import com.example.enrichpro.Entity.ProviderKey;
import com.example.enrichpro.dto.EnrichmentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LushaService {

    private final RestTemplate restTemplate;

    private final ProviderKeyService providerKeyService;

    @Value("${lusha.api-url}")
    private String lushaApiUrl;

    /*
     * Maximum retries
     */
    private static final int MAX_RETRIES = 10;

    /*
     * Retry counter
     */
    private static final ThreadLocal<Integer> retryCount =
            ThreadLocal.withInitial(() -> 0);

    public EnrichmentRequest enrichLinkedin(
            EnrichmentRequest request
    ) {

        String linkedinUrl =
                request.getLinkedinUrl();

        int currentRetryCount =
                retryCount.get();

        log.info(
                "Starting enrichment for URL: {} Retry: {}/{}",
                linkedinUrl,
                currentRetryCount,
                MAX_RETRIES
        );

        if (
                linkedinUrl == null ||
                        linkedinUrl.trim().isEmpty()
        ) {

            request.setStatus(
                    "FAILED"
            );

            return request;
        }

        ProviderKey currentProviderKey = null;

        try {

            /*
             * Get active provider key
             */
            currentProviderKey =
                    providerKeyService.getAvailableKey();

            log.info(
                    "Using Provider Key ID: {}",
                    currentProviderKey.getId()
            );

            /*
             * Call Lusha API
             */
            Map<String, Object> response =
                    callLushaApi(
                            linkedinUrl,
                            currentProviderKey.getApiKey()
                    );

            log.info(
                    "FULL LUSHA RESPONSE: {}",
                    response
            );

            /*
             * Safe contact extraction from V3 response
             */
            List<Map<String, Object>> results = (List<Map<String, Object>>) response.get("results");

            if (results == null || results.isEmpty()) {
                log.error("Lusha response missing or empty results");
                request.setStatus("FAILED");
                retryCount.remove();
                return request;
            }

            Map<String, Object> contact = results.get(0);


            /*
             * Error detection
             */
            Map<String, Object> error =
                    (Map<String, Object>)
                            contact.get("error");

            log.info(
                    "Parsed Error Object: {}",
                    error
            );

            if (
                    error != null
            ) {

                String errorName =
                        String.valueOf(
                                error.get("name")
                        );

                log.warn(
                        "Lusha API returned error: {}",
                        errorName
                );

                /*
                 * OUT OF CREDIT
                 */
                if (
                        errorName != null &&
                                (
                                        errorName.contains(
                                                "OUT_OF_CREDIT"
                                        ) ||
                                                errorName.contains(
                                                        "NO_CREDITS"
                                                ) ||
                                                errorName.contains(
                                                        "CREDIT"
                                                )
                                )
                ) {

                    log.warn(
                            "Provider key {} exhausted",
                            currentProviderKey.getId()
                    );

                    providerKeyService
                            .markCurrentKeyAsExhausted(
                                    currentProviderKey
                            );

                    return retryWithNextKey(
                            request,
                            currentRetryCount
                    );
                }

                /*
                 * RATE LIMIT
                 */
                if (
                        errorName.contains(
                                "RATE_LIMIT"
                        ) ||
                                errorName.contains(
                                        "429"
                                )
                ) {

                    log.warn(
                            "Provider key {} rate limited",
                            currentProviderKey.getId()
                    );

                    providerKeyService
                            .markCurrentKeyAsRateLimited(
                                    currentProviderKey
                            );

                    return retryWithNextKey(
                            request,
                            currentRetryCount
                    );
                }

                /*
                 * INVALID KEY
                 */
                if (
                        errorName.contains(
                                "UNAUTHORIZED"
                        ) ||
                                errorName.contains(
                                        "INVALID"
                                )
                ) {

                    log.warn(
                            "Provider key {} invalid",
                            currentProviderKey.getId()
                    );

                    providerKeyService
                            .markCurrentKeyAsInvalid(
                                    currentProviderKey
                            );

                    return retryWithNextKey(
                            request,
                            currentRetryCount
                    );
                }

                log.error(
                        "Unhandled Lusha API error: {}",
                        errorName
                );

                request.setStatus(
                        "FAILED"
                );

                retryCount.remove();

                return request;
            }

            /*
             * Full Name
             */
            request.setFullName(
                    extractValue(
                            contact,
                            "fullName"
                    )
            );

            /*
             * Company
             */
            Map<String, Object> company =
                    (Map<String, Object>)
                            contact.get("company");

            if (
                    company != null
            ) {

                request.setCompany(
                        extractValue(
                                company,
                                "name"
                        )
                );
            }

            /*
             * Emails
             */
            List<Map<String, Object>> emails =
                    (List<Map<String, Object>>)
                            contact.get("emails");

            if (
                    emails != null &&
                            !emails.isEmpty()
            ) {

                String allEmails =
                        emails.stream()
                                .map(
                                        email ->
                                                email.get("email")
                                                        .toString()
                                )
                                .collect(
                                        Collectors.joining(
                                                ", "
                                        )
                                );

                request.setEmail(
                        allEmails
                );
            }

            /*
             * Phones
             */
            List<Map<String, Object>> phones =
                    (List<Map<String, Object>>)
                            contact.get("phones");

            if (
                    phones != null &&
                            !phones.isEmpty()
            ) {

                String allPhones =
                        phones.stream()
                                .map(
                                        phone ->
                                                "'" +
                                                        phone.get("number")
                                                                .toString()
                                )
                                .collect(
                                        Collectors.joining(
                                                ", "
                                        )
                                );

                request.setPhone(
                        allPhones
                );
            }

            request.setStatus(
                    "SUCCESS"
            );

            /*
             * Decrement credits
             */
            providerKeyService.decrementCredits(
                    currentProviderKey.getId()
            );

            log.info(
                    "Enrichment successful"
            );

            retryCount.remove();

            return request;

        } catch (
                HttpClientErrorException e
        ) {

            log.error(
                    "Lusha API client error. Status: {} Retry: {}",
                    e.getStatusCode(),
                    currentRetryCount
            );

            log.error(
                    "Lusha Error Body: {}",
                    e.getResponseBodyAsString()
            );

            /*
             * 401 INVALID KEY
             */
            if (
                    e.getStatusCode().value() == 401
            ) {

                providerKeyService
                        .markCurrentKeyAsInvalid(
                                currentProviderKey
                        );

                return retryWithNextKey(
                        request,
                        currentRetryCount
                );
            }

            /*
             * 402 NO CREDITS
             */
            if (
                    e.getStatusCode().value() == 402
            ) {

                providerKeyService
                        .markCurrentKeyAsExhausted(
                                currentProviderKey
                        );

                return retryWithNextKey(
                        request,
                        currentRetryCount
                );
            }

            /*
             * 429 RATE LIMIT
             */
            if (
                    e.getStatusCode().value() == 429
            ) {

                providerKeyService
                        .markCurrentKeyAsRateLimited(
                                currentProviderKey
                        );

                return retryWithNextKey(
                        request,
                        currentRetryCount
                );
            }

            request.setStatus(
                    "FAILED"
            );

            retryCount.remove();

            return request;

        } catch (
                HttpServerErrorException e
        ) {

            log.error(
                    "Lusha server error",
                    e
            );

            request.setStatus(
                    "FAILED"
            );

            retryCount.remove();

            return request;

        } catch (
                Exception e
        ) {

            log.error(
                    "Unexpected enrichment error",
                    e
            );

            request.setStatus(
                    "FAILED"
            );

            retryCount.remove();

            return request;
        }
    }

    /*
     * Retry logic
     */
    private EnrichmentRequest retryWithNextKey(
            EnrichmentRequest request,
            int currentRetryCount
    ) {

        int newRetryCount =
                currentRetryCount + 1;

        if (
                newRetryCount > MAX_RETRIES
        ) {

            log.error(
                    "Max retries exceeded"
            );

            request.setStatus(
                    "FAILED"
            );

            retryCount.remove();

            return request;
        }

        retryCount.set(
                newRetryCount
        );

        log.info(
                "Retrying with next provider key"
        );

        return enrichLinkedin(
                request
        );
    }

    private Map<String, Object> callLushaApi(
            String linkedinUrl,
            String apiKey
    ) {

        HttpHeaders headers =
                new HttpHeaders();

        headers.set(
                "api_key",
                apiKey
        );

        headers.setContentType(
                MediaType.APPLICATION_JSON
        );

        String cleanedLinkedinUrl =
                linkedinUrl.trim();

        if (
                cleanedLinkedinUrl.endsWith("/")
        ) {

            cleanedLinkedinUrl =
                    cleanedLinkedinUrl.substring(
                            0,
                            cleanedLinkedinUrl.length() - 1
                    );
        }

        Map<String, Object> body = new HashMap<>();
        Map<String, String> contactIdentifier = new HashMap<>();
        contactIdentifier.put("linkedinUrl", cleanedLinkedinUrl);
        body.put("contacts", Collections.singletonList(contactIdentifier));
        body.put("reveal", List.of("emails", "phones"));


        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(
                        body, headers
                );

        log.info(
                "Calling Lusha URL: {}",
                lushaApiUrl
        );

        ResponseEntity<Map> response =
                restTemplate.exchange(
                        lushaApiUrl,
                        HttpMethod.POST,
                        entity,
                        Map.class
                );

        log.info(
                "Lusha Response Status: {}",
                response.getStatusCode()
        );

        log.info(
                "Lusha Response Body: {}",
                response.getBody()
        );

        if (
                response.getBody() == null
        ) {

            throw new RuntimeException(
                    "Empty response from Lusha"
            );
        }

        return response.getBody();
    }

    private String extractValue(
            Map<String, Object> data,
            String key
    ) {

        if (
                data == null
        ) {

            return "N/A";
        }

        Object value =
                data.get(key);

        if (
                value == null
        ) {

            return "N/A";
        }

        return value.toString();
    }
}
