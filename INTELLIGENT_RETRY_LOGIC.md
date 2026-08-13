# Intelligent Retry Logic for Provider Keys

## Overview
The `LushaService` has been updated with intelligent retry logic that automatically switches to the next available provider key when the current key encounters errors.

## Changes Made to LushaService.enrichLinkedin()

### 1. **402 Payment/Credit Limit Exceeded**
- **Condition**: When Lusha API returns a 402 status code
- **Action**: 
  - Marks the current provider key as `EXHAUSTED`
  - Automatically retries with the next available provider key
  - Logs a warning about the exhausted key
- **Purpose**: Prevents wasting time on exhausted API keys; seamlessly switches to the next one

### 2. **401 Unauthorized (Invalid API Key)**
- **Condition**: When Lusha API returns a 401 status code
- **Action**:
  - Marks the current provider key as `DISABLED`
  - Automatically retries with the next available provider key
  - Logs an error about the invalid key
- **Purpose**: Removes invalid/compromised API keys from the rotation

### 3. **429 Rate Limited**
- **Condition**: When Lusha API returns a 429 status code
- **Action**:
  - Marks the current provider key as `LOW_QUOTA`
  - Automatically retries with the next available provider key
  - Logs a warning about rate limiting
- **Purpose**: Handles temporary rate limiting by switching to another key

## How It Works

```
1. Request comes in with LinkedIn URL
2. System fetches first available ACTIVE provider key (highest priority, remaining credits > 0)
3. If API call fails with 402/401/429:
   - Mark current key appropriately (EXHAUSTED/DISABLED/LOW_QUOTA)
   - Recursively call enrichLinkedin() with same request
   - System fetches next available key
   - Retry the request
4. If all keys are exhausted, returns FAILED status
5. On SUCCESS, decrement credits for that key
```

## Example Flow with 3 Keys

```
Scenario: API Key #2 has hit credit limit

Request → getAvailableKey() → Key ID: 2 (priority 1)
                ↓
Call Lusha API → 402 Payment Required
                ↓
Mark Key #2 as EXHAUSTED
                ↓
Retry enrichLinkedin()
                ↓
getAvailableKey() → Key ID: 3 (priority 2) [Key #2 is now inactive]
                ↓
Call Lusha API → SUCCESS ✓
                ↓
Decrement credits for Key #3
```

## Database Status Values

- **ACTIVE**: Key is ready to use
- **LOW_QUOTA**: Key has remaining credits but approaching limit (< 5 credits)
- **EXHAUSTED**: Key has no more credits (marked by 402 error)
- **DISABLED**: Key is invalid or unauthorized (marked by 401 error)

## Logging

All retry operations are logged with clear messages:
- "Provider key {id} has hit payment/credit limit"
- "Provider key {id} is invalid (401)"
- "Provider key {id} is rate-limited (429)"
- "Attempting to retry with next available provider key"

## Error Handling

If retry fails (e.g., all keys are exhausted), the request status is set to `FAILED` and the error is logged.

## Benefits

1. **No Manual Intervention**: System automatically uses the next available key
2. **Optimized Processing**: Doesn't waste time on exhausted keys
3. **Better Resource Utilization**: Distributes load across multiple API keys
4. **Automatic Cleanup**: Invalid/exhausted keys are automatically marked
5. **Seamless Failover**: Users never know about key switching
