# ShareSpace Backend API Documentation

## Introduction

The ShareSpace API layer provides endpoints for communication between the frontend and backend application.

## Main API Components

| Component | Responsibility |
|---|---|
| ApiServer.java | Initializes the API server |
| BookingRoutes.java | Handles booking-related operations |
| NotificationRoutes.java | Handles notification-related requests |
| PushService.java | Supports push notification functionality |

## API Responsibilities

### Booking Management
- Process booking-related requests.
- Connect API operations with booking functionality.
- Support communication between the client and backend.

### Notification Management
- Handle notification-related requests.
- Support notification history and delivery functionality.
- Connect notification routes with the notification service.

## API Testing

API endpoints should be tested using appropriate HTTP requests. Verify successful responses, invalid inputs and error handling.

**Note:** Refer to the actual route definitions in the source code for endpoint URLs, HTTP methods and request parameters.
