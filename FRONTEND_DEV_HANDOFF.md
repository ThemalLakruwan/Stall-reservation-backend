# Frontend Developer Handoff - BookFair Platform

## Goal
This document gives frontend developers everything needed to run backend services locally, integrate APIs, and build user/admin flows with correct request and response contracts.

## 1. High-Level Architecture
- All frontend requests must go to API Gateway.
- API Gateway validates JWT and forwards user identity headers to downstream services.
- Reservation service integrates with stall service internally to lock and unlock stalls.

### API Entry Point
- Base URL: `http://localhost:8086`

### Service Routing
- Auth APIs: `/api/auth/**` -> Auth Service (8080)
- Stall APIs: `/api/stalls/**` -> Stall Service (8082)
- Reservation APIs: `/api/reservations/**` -> Reservation Service (8083)
- Profile APIs: `/profiles/**` -> Profile Service (8081)

## 2. Role Model and Permissions
- `ADMIN` (Organizer): Full management permissions on stalls and admin reservation views.
- `USER` (Publisher/Vendor): Read-only stall views and own reservation operations.

### Frontend UI Rules
- Show stall create/manage actions only for admin users.
- Show list/map/availability to all authenticated users.
- Show reservation admin pages only for admin users.

## 3. Authentication Model
- Login response includes JWT token and role.
- Send token in every protected request:
  - Header: `Authorization: Bearer <token>`
- Public endpoints:
  - `POST /api/auth/registeruser`
  - `POST /api/auth/login`
  - `GET /api/reservations/verify-qr?code=...`

### Suggested Frontend Storage
- Store token in memory-first (recommended) or secure storage strategy used in your app.
- Keep role and userId in state for route guards and role-aware rendering.

## 4. API Contracts for Frontend

## 4.1 Register User
- `POST /api/auth/registeruser`
```json
{
  "email": "publisher1@example.com",
  "password": "password123",
  "owner": "Publisher One",
  "contactNumber": "+94771234567",
  "companyName": "Alpha Publications"
}
```

## 4.2 Login
- `POST /api/auth/login`
```json
{
  "email": "publisher1@example.com",
  "password": "password123"
}
```

Expected response fields used by frontend:
- `data.token`
- `data.userId`
- `data.role`
- `data.email`
- `data.companyName`

## 4.3 Stall Listing
- `GET /api/stalls`
- `GET /api/stalls/available`

Typical stall payload:
```json
{
  "id": 1,
  "name": "Stall A1",
  "location": "Hall A - 01",
  "size": "MEDIUM",
  "price": 15000,
  "status": "AVAILABLE",
  "description": "Main aisle corner stall"
}
```

## 4.4 Create Reservation
- `POST /api/reservations`
```json
{
  "stallIds": ["1", "2"],
  "startDate": "2026-03-20",
  "endDate": "2026-03-22",
  "genres": ["Fiction", "Science"],
  "notes": "Need nearby power outlets"
}
```

Important:
- `stallIds` is an array, not a single `stallId`.
- `startDate` and `endDate` are required and must be future dates.
- Max 3 stalls per reservation request.

Reservation response fields commonly needed by frontend:
- `id`
- `stallIds`
- `status`
- `paymentStatus`
- `totalPrice`
- `genres`
- `notes`
- `createdAt`
- `confirmedAt`

## 4.5 Reservation Operations
- `GET /api/reservations/my-reservations`
- `GET /api/reservations/{id}`
- `PATCH /api/reservations/{id}/genres`
```json
{ "genres": ["Fiction", "Business"] }
```
- `PATCH /api/reservations/{id}/cancel`
```json
{ "reason": "Unable to attend" }
```
- `GET /api/reservations/{id}/qrcode`
- `GET /api/reservations/{id}/qrcode/download`
- `GET /api/reservations/verify-qr?code=<QR_CODE>` (public)

## 4.6 Admin Reservation Operations
- `GET /api/reservations/admin/all`
- `GET /api/reservations/admin/status/{status}`

Allowed status values: `PENDING`, `CONFIRMED`, `CANCELLED`, `COMPLETED`

## 5. Inter-Service Behavior You Should Know
When a reservation is created:
1. Reservation service validates selected stalls.
2. Reservation service locks each stall via stall service contract:
   - `PATCH /api/stalls/{id}/status`
   - Body: `{ "status": "RESERVED" }`
   - Header sent by service: `X-User-Role: ADMIN`
3. If lock fails (already reserved), reservation creation fails.

When a reservation is cancelled:
1. Reservation status becomes `CANCELLED`.
2. Reservation service unlocks stalls by setting status to `AVAILABLE`.

Frontend impact:
- If user sees reservation create failure, treat it as stock/availability conflict and prompt to refresh stall list.

## 6. Error Handling Contract for Frontend
### 401 Unauthorized
- Token missing/invalid/expired.
- Action: redirect to login.

### 403 Forbidden
- User lacks role permissions.
- Action: show access denied UI.

### 400 Bad Request
- Validation or business rule errors (invalid dates, over limit, already reserved).
- Action: show server message near form controls.

### 404 Not Found
- Resource missing (reservation, stall, QR).
- Action: show not found state.

## 7. CORS and Local Frontend Ports
Configured origins:
- `http://localhost:3000`
- `http://localhost:5173`
- `http://localhost:5174`

Supported methods include `PATCH`, so reservation update/cancel works from frontend.

## 8. How to Run All Services Locally (Windows)
Open separate terminals and run in this order.

## 8.1 Auth Service
```powershell
cd "C:\Users\acer\Desktop\Archi\New\Auth-Service"
.\mvnw spring-boot:run
```

## 8.2 Profile Service
```powershell
cd "C:\Users\acer\Desktop\Archi\New\profile-service"
.\mvnw spring-boot:run
```

## 8.3 Stall Service
```powershell
cd "C:\Users\acer\Desktop\Archi\New\stall-service-management"
.\mvnw spring-boot:run
```

## 8.4 Reservation Service
```powershell
cd "C:\Users\acer\Desktop\Archi\New\reservation-management-service"
.\mvnw spring-boot:run
```

## 8.5 API Gateway
```powershell
cd "C:\Users\acer\Desktop\Archi\New\api-gateway\api-gateway"
.\mvnw spring-boot:run
```

## 8.6 Verify Ports
```powershell
$ports = 8080,8081,8082,8083,8086
foreach ($port in $ports) {
  if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
    Write-Output "PORT $port UP"
  } else {
    Write-Output "PORT $port DOWN"
  }
}
```

## 9. Frontend Integration Checklist
1. Set API base URL to `http://localhost:8086`.
2. Implement auth token interceptor for protected calls.
3. Add role-based route guards for admin pages.
4. Use `stallIds` array payload for reservation create.
5. Refresh stall availability after reservation create/cancel.
6. Handle 400 conflicts with actionable UI messages.
7. Test QR verify flow from both authenticated and public contexts.

## 10. Recommended Postman Assets
- Testing guide: `POSTMAN_TESTING_GUIDE.md`
- Collection file: `BookFair_Microservices_API.postman_collection.json`

If frontend team follows this contract and the startup sequence, they can build and test complete user and admin flows against local backend services.
