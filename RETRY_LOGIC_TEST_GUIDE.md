# Provider Key Retry Logic - Test Scenario

## Current Setup
- **Total Provider Keys**: 4 (ID: 1, 2, 3, 4)
- **You mentioned**: 3 keys left (Key #2 just exhausted, so 3 more available)

## What Happens Now When Key #2 Returns 402

### Before Update:
```
1. Request with LinkedIn URL
2. Get Key #2 (Priority 1)
3. API returns 402 (Payment Limit)
4. Error logged
5. Status: FAILED ❌
6. Key #2 still marked as ACTIVE (wasted on next request)
```

### After Update:
```
1. Request with LinkedIn URL
2. Get Key #2 (Priority 1)
3. API returns 402 (Payment Limit)
4. Log: "Provider key 2 has hit payment/credit limit"
5. Mark Key #2 as EXHAUSTED + set active=false
6. Log: "Attempting to retry with next available provider key"
7. Recursively call enrichLinkedin() again
8. Get Key #3 (Next priority, now #1 available)
9. API returns SUCCESS ✓
10. Decrement credits for Key #3
11. Status: SUCCESS ✓
12. User never knows about the switching!
```

## All Supported Error Codes

| Error Code | Meaning | Action |
|-----------|---------|--------|
| 402 | Payment Limit/Credits Exhausted | Mark EXHAUSTED → Retry with next key |
| 401 | Unauthorized/Invalid API Key | Mark DISABLED → Retry with next key |
| 429 | Rate Limited | Mark LOW_QUOTA → Retry with next key |
| 5xx | Server Error | Mark FAILED, don't retry |
| Other | Other Error | Mark FAILED, don't retry |

## How getAvailableKey() Works

The query finds the first key matching ALL these conditions:
```sql
WHERE 
  status = 'ACTIVE' 
  AND active = true 
  AND remainingCredits > 0
ORDER BY priority ASC  -- Highest priority first
LIMIT 1
```

So when Key #2 is marked EXHAUSTED and set to `active=false`:
- Next call to `getAvailableKey()` will skip it
- Returns Key #3 (next in priority order)

## Example Logs You'll See

```
INFO: Starting LinkedIn enrichment for URL: https://www.linkedin.com/in/xxx
INFO: Using Provider Key ID: 2
INFO: Calling Lusha URL: https://api.lusha.com/v2/person?linkedinUrl=...
ERROR: Lusha API client error: 402 PAYMENT_REQUIRED
ERROR: Lusha Error Body: {"message":"You've reached your credit limit..."}
WARN: Provider key 2 has hit payment/credit limit
INFO: Attempting to retry with next available provider key
INFO: Starting LinkedIn enrichment for URL: https://www.linkedin.com/in/xxx  [RETRY]
INFO: Using Provider Key ID: 3  [SWITCHED TO KEY #3]
INFO: Calling Lusha URL: https://api.lusha.com/v2/person?linkedinUrl=...
INFO: FULL LUSHA RESPONSE: {...}
INFO: Credits decremented for ProviderKey ID: 3 Remaining: X
INFO: LinkedIn enrichment completed successfully
```

## Testing Steps

1. **Verify Current Key Status**:
   ```
   SELECT id, api_key, status, active, remainingCredits FROM provider_key ORDER BY priority;
   ```

2. **Send Enrichment Request**:
   ```
   GET http://localhost:8080/enrich?linkedin=https://www.linkedin.com/in/test
   ```

3. **Check Key #2 Status** (should be EXHAUSTED):
   ```
   SELECT id, status, active FROM provider_key WHERE id = 2;
   ```

4. **Send Another Request** - Should use Key #3:
   ```
   GET http://localhost:8080/enrich?linkedin=https://www.linkedin.com/in/another
   ```

5. **Verify in Logs** - You should see "Using Provider Key ID: 3"

## Limitations & Future Enhancements

### Current:
- ✓ Automatic retry with next key
- ✓ Handles 402, 401, 429 errors
- ✓ Marks keys appropriately
- ✓ Logs all actions

### Could Add Later:
- [ ] Exponential backoff for 429 errors
- [ ] Database-based retry queue for failed requests
- [ ] Metrics/monitoring dashboard
- [ ] API key rotation scheduling
- [ ] Alert system for all keys exhausted
