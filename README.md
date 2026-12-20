# Multi-Tenant Enterprise Workforce & IT Service Portal

![CI Status](https://github.com/lokeshh301/workforce-it-portal/actions/workflows/ci.yml/badge.svg)

A production-grade **Multi-Tenant Enterprise Workforce & IT Service Portal** built with **Java 17, Spring Boot 3, Spring Security (JWT + RBAC), Spring Data JPA, Hibernate, MySQL 8, React.js (Vite + Axios), JUnit 5, and Mockito**.

---

## Live Demo & API Access

* **Frontend Web App (Vercel):** https://workforce-it-portal-frontend.vercel.app
* **Backend API / Swagger UI (Render):** https://workforce-it-portal.onrender.com/swagger-ui.html

> **Note:** The backend is hosted on Render's free tier and spins down after ~15 minutes of inactivity. The very first login request typically takes **30–50 seconds** to wake the server up.

<img width="800" height="350" alt="ScreenRecording2026-12-20214615-ezgif com-video-to-gif-converter" src="https://github.com/user-attachments/assets/737e3282-ce40-4090-9c41-7c997298bf2a" />



### Demo Credentials
| Role | Organization | Email | Password |
| :--- | :--- | :--- | :--- |
| **Admin** | Acme Corp | `admin@acme.com` | `Password@123` |
| **Manager** | Acme Corp | `manager@acme.com` | `Password@123` |
| **Employee** | Acme Corp | `employee@acme.com` | `Password@123` |
| **Admin** | Globex Industries | `admin@globex.com` | `Password@123` |

---

## Architecture Overview

```
+-----------------------------------------------------------------------------------+
|                                  React 18 (Vite)                                  |
|   [Login]  --->  [ProtectedRoute (JWT + Role Guard)]  --->  [Role Dashboards]     |
|                                      |                                            |
|                              Axios Interceptor                                    |
|                        (Bearer Token + Tenant Header)                             |
+--------------------------------------|--------------------------------------------+
                                       | HTTPS / REST JSON
                                       v
+-----------------------------------------------------------------------------------+
|                            Spring Boot 3 API Gateway                              |
|  +-----------------------------------------------------------------------------+  |
|  | Security Filter Chain:                                                      |  |
|  |  JwtAuthenticationFilter -> TenantContextHolder -> @PreAuthorize RBAC       |  |
|  +-----------------------------------------------------------------------------+  |
|                                      |                                            |
|  +-----------------------+  +--------------------+  +--------------------------+  |
|  |   AuthController      |  | AttendanceController| |     TicketController     |  |
|  +-----------------------+  +--------------------+  +--------------------------+  |
|             |                         |                          |                |
|  +-----------------------+  +--------------------+  +--------------------------+  |
|  |     AuthService       |  | AttendanceService  |  |      TicketService       |  |
|  +-----------------------+  +--------------------+  +--------------------------+  |
|             |                         |                          |                |
|  +-----------------------------------------------------------------------------+  |
|  | Spring Data JPA Repositories (Tenant-Scoped Queries & Optimistic Locking)   |  |
|  +-----------------------------------------------------------------------------+  |
+--------------------------------------|--------------------------------------------+
                                       | JDBC / HikariCP
                                       v
+-----------------------------------------------------------------------------------+
|                             MySQL 8 (Flyway Managed)                              |
|  [tenants] | [users] | [roles] | [attendance_logs] | [it_tickets] | [audit_logs]  |
+-----------------------------------------------------------------------------------+
```

---

## Core Engineering Highlights

1. **Multi-Tenant Isolation:** Shared-database, shared-schema architecture where every domain table carries `tenant_id` as the leading composite index column and queries strictly filter by authenticated `TenantContext`.
2. **Stateless JWT + Granular RBAC:** Custom `JwtAuthenticationFilter` hydrates `CustomUserDetails` (`userId`, `tenantId`, `roles`) and populates thread-local `TenantContext`. `@PreAuthorize` enforces `ROLE_ADMIN`, `ROLE_MANAGER`, and `ROLE_EMPLOYEE` boundaries.
3. **Workforce Attendance Engine:** Prevents duplicate daily check-ins at both the service layer and database unique constraint level (`uk_attendance_tenant_user_date`), calculates total work minutes on check-out, and restricts manager approvals to direct reports.
4. **IT Ticket Lifecycle & SLA Engine:** Enforces strict state machine transitions (`OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED`), calculates dynamic SLA deadlines by priority (`CRITICAL`: 4h, `HIGH`: 8h, `MEDIUM`: 24h, `LOW`: 72h), uses `@Version` optimistic locking, and records immutable audit logs on every state/assignment change.
5. **RFC 7807 ProblemDetail Error Handling:** Centralized `@RestControllerAdvice` returns standardized `application/problem+json` responses with field-level validation diagnostics.

---

## REST API Endpoints

| Method | Endpoint | Roles Allowed | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Public | Authenticate user & issue JWT with `tenantId` + `roles` |
| `POST` | `/api/v1/attendance/check-in` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Daily check-in (blocks duplicates) |
| `POST` | `/api/v1/attendance/check-out` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Daily check-out & duration calculation |
| `GET` | `/api/v1/attendance/me` | `EMPLOYEE`, `MANAGER`, `ADMIN` | View own attendance logs |
| `GET` | `/api/v1/attendance/team` | `MANAGER`, `ADMIN` | View direct reports' attendance logs |
| `PATCH` | `/api/v1/attendance/{id}/approve` | `MANAGER`, `ADMIN` | Approve/flag team member attendance |
| `POST` | `/api/v1/tickets` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Create IT ticket with auto SLA deadline |
| `GET` | `/api/v1/tickets` | `EMPLOYEE`, `MANAGER`, `ADMIN` | List tickets (scoped by role & tenant) |
| `GET` | `/api/v1/tickets/{id}` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Get ticket details & audit history |
| `PATCH` | `/api/v1/tickets/{id}/assign` | `MANAGER`, `ADMIN` | Assign ticket to an agent |
| `PATCH` | `/api/v1/tickets/{id}/status` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Transition ticket status + audit trail |

---

## Importing into Eclipse IDE

1. Extract `workforce-it-portal.zip`.
2. Open **Eclipse IDE for Enterprise Java and Web Developers**.
3. Go to **File -> Import -> Maven -> Existing Maven Projects**.
4. Browse to `workforce-it-portal/backend` and select `pom.xml`.
5. Click **Finish** and wait for Maven dependencies and MapStruct annotation processors to build.
6. Create MySQL database `workforce_portal` (or allow JDBC `createDatabaseIfNotExist=true`), configure `DB_USER` / `DB_PASSWORD`, and run `WorkforceItPortalApplication.java`.
7. For the frontend, navigate to `workforce-it-portal/frontend`, run `npm install && npm run dev`.
