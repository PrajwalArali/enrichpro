# Intelligent Provider Key Retry Logic - Implementation Summary

## Problem Solved
When Lusha API returns a 402 error (payment/credit limit reached), the application was:
- ❌ Failing the entire enrichment request
- ❌ Keeping the exhausted key marked as ACTIVE
- ❌ Wasting future requests on the same exhausted key

## Solution Implemented
Updated `LushaService.enrichLinkedin()` to automatically switch to the next available provider key when errors occur.

---

## Code Changes

### File Modified:
`src/main/java/com/example/enrichpro/service/LushaService.java`

### Key Modifications:

#### 1. Added Provider Key Tracking
```java
ProviderKey currentProviderKey = null;  // Track current key for error handling
```

#### 2. Error-Specific Handling with Auto-Retry

**For 402 Errors (Payment Limit):**
```java
if (e.getStatusCode().value() == 402) {
    log.warn("Provider key {} has hit payment/credit limit", currentProviderKey.getId());
    providerKeyService.markCurrentKeyAsExhausted(currentProviderKey);
    log.info("Attempting to retry with next available provider key");
    try {
        return enrichLinkedin(request);  // RECURSIVE RETRY
    } catch (Exception retryException) {
        request.setStatus("FAILED");
        return request;
    }
}
```

**For 401 Errors (Invalid API Key):**
```java
else if (e.getStatusCode().value() == 401) {
    log.error("Provider key {} is invalid (401)", currentProviderKey.getId());
    providerKeyService.markCurrentKeyAsInvalid(currentProviderKey);
    log.info("Attempting to retry with next available provider key");
    try {
        return enrichLinkedin(request);  // RECURSIVE RETRY
    } catch (Exception retryException) {
        request.setStatus("FAILED");
        return request;
    }
}
```

**For 429 Errors (Rate Limited):**
```java
else if (e.getStatusCode().value() == 429) {
    log.warn("Provider key {} is rate-limited (429)", currentProviderKey.getId());
    providerKeyService.markCurrentKeyAsRateLimited(currentProviderKey);
    log.info("Attempting to retry with next available provider key");
    try {
        return enrichLinkedin(request);  // RECURSIVE RETRY
    } catch (Exception retryException) {
        request.setStatus("FAILED");
        return request;
    }
}
```

---

## How It Works - Step by Step

### Example: You have Keys 1, 2, 3, 4 (Priority Order)

```
Step 1: Request arrives
   ↓
Step 2: getAvailableKey() returns Key #2 (highest priority ACTIVE key)
   ↓
Step 3: Call Lusha API with Key #2
   ↓
Step 4: API returns 402 (Credit Limit)
   ↓
Step 5: System marks Key #2 as EXHAUSTED + active=false
   ↓
Step 6: Recursively calls enrichLinkedin() with SAME request
   ↓
Step 7: getAvailableKey() returns Key #3 (next priority, Key #2 now filtered out)
   ↓
Step 8: Call Lusha API with Key #3
   ↓
Step 9: API returns SUCCESS ✓
   ↓
Step 10: Decrement credits for Key #3
   ↓
Step 11: Return SUCCESS to user
```

---

## Database Changes (No SQL Needed)

The existing `ProviderKeyService` methods already handle all the marking:

- `markCurrentKeyAsExhausted(providerKey)` → Sets status=EXHAUSTED, active=false
- `markCurrentKeyAsInvalid(providerKey)` → Sets status=DISABLED, active=false  
- `markCurrentKeyAsRateLimited(providerKey)` → Sets status=LOW_QUOTA

---

## Supported Error Codes

| HTTP Code | Error Name | Handling | Retry? |
|-----------|-----------|----------|--------|
| **402** | Payment Required | Mark EXHAUSTED | ✓ YES |
| **401** | Unauthorized | Mark DISABLED | ✓ YES |
| **429** | Too Many Requests | Mark LOW_QUOTA | ✓ YES |
| **5xx** | Server Error | Generic error | ✗ NO |
| Other | Other Errors | Generic error | ✗ NO |

---

## Expected Log Output

When a 402 error occurs:

```
2026-05-26T16:15:25.181+05:30 INFO: Using Provider Key ID: 2
2026-05-26T16:15:26.211+05:30 ERROR: Lusha API client error: 402 PAYMENT_REQUIRED
2026-05-26T16:15:26.211+05:30 ERROR: Lusha Error Body: {"message":"You've reached your credit limit..."}
2026-05-26T16:15:26.211+05:30 WARN: Provider key 2 has hit payment/credit limit
2026-05-26T16:15:26.211+05:30 INFO: Attempting to retry with next available provider key
2026-05-26T16:15:26.212+05:30 INFO: Starting LinkedIn enrichment for URL: https://www.linkedin.com/in/xxx
2026-05-26T16:15:26.212+05:30 INFO: Using Provider Key ID: 3
2026-05-26T16:15:26.500+05:30 INFO: LinkedIn enrichment completed successfully
```

---

## Benefits

| Benefit | Impact |
|---------|--------|
| **Automatic Failover** | No manual intervention needed |
| **Zero User Impact** | Users see SUCCESS instead of FAILED |
| **Resource Optimization** | Uses all available API keys efficiently |
| **Self-Healing** | Invalid keys automatically removed from rotation |
| **Better Logging** | Clear visibility into which keys were exhausted |
| **Scalability** | Works with any number of provider keys |

---

## Testing

### Scenario: Key #2 is exhausted but you have Keys 1, 3, 4 available

1. **Verify Initial State**:
   ```
   SELECT id, status, active, remainingCredits FROM provider_key ORDER BY priority;
   ```

2. **Send First Request**:
   ```
   GET http://localhost:8080/enrich?linkedin=https://www.linkedin.com/in/test-1
   ```
   → Uses Key #2 → Returns 402 → Retries with Key #3 → SUCCESS

3. **Send Second Request**:
   ```
   GET http://localhost:8080/enrich?linkedin=https://www.linkedin.com/in/test-2
   ```
   → Uses Key #3 → SUCCESS (Key #2 already marked EXHAUSTED)

4. **Verify Key Status Changed**:
   ```
   SELECT id, status, active FROM provider_key WHERE id = 2;
   ```
   → Should show: EXHAUSTED, false

---

## Recursive Retry Logic

The retry uses **recursive function calls** instead of loops:

```
enrichLinkedin(request) 
  → 402 error
  → markCurrentKeyAsExhausted()
  → return enrichLinkedin(request)  ← Same request, new key fetched
    → Try again with next available key
    → Either SUCCESS or FAILED
```

**Safeguards**:
- Recursive depth is limited by number of available keys
- When all keys are exhausted, throws exception caught by outer try-catch
- Exception caught → request.setStatus("FAILED") returned to user

---

## No Breaking Changes

✓ All existing code remains compatible  
✓ No database schema changes needed  
✓ No API changes  
✓ Backward compatible with current implementations  

---

## Next Steps (Optional Enhancements)

1. **Add Exponential Backoff** for 429 errors
2. **Implement Retry Queue** for storing failed requests
3. **Add Metrics Dashboard** to monitor key usage
4. **Auto-rotate Keys** based on schedule
5. **Alert System** when all keys are exhausted
