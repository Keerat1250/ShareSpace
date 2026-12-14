# ShareSpace Testing Guide

## Introduction

Testing helps verify that the ShareSpace application behaves correctly and reliably.

## Functional Testing Areas

| Module | Test Scenario |
|---|---|
| Authentication | Verify valid and invalid login details |
| Registration | Check required fields and duplicate email handling |
| Resource Management | Verify resource creation and updates |
| Booking Management | Test booking requests, approvals and cancellations |
| Notifications | Verify notification-related operations |
| Database | Check whether changes are correctly stored |

## Negative Testing

The following cases should also be tested:

- Empty form submissions.
- Invalid user credentials.
- Duplicate registration attempts.
- Requests for unavailable resources.
- Invalid booking information.
- Unauthorized operations.
- Database connection failures.

## Database Verification

Use SQL SELECT queries to verify whether application operations produce the expected database changes.

## Testing Outcome

Record the actual result of each test case and compare it with the expected result. Report failures and retest after corrections.

