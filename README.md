# 🎟️ EventForge

**Multi-Tenant Event Management, Dynamic Registration & QR Ticketing Platform**

* **🎥 Video Walkthrough (6 - 7 Min Demo):** [https://youtu.be/OdokZhYcerg](https://www.google.com/search?q=https%3A%2F%2Fyoutu.be%2FOdokZhYcerg)

* **🌐 Live Frontend:** [https://event-forge-sable.vercel.app](https://www.google.com/search?q=https%3A%2F%2Fevent-forge-sable.vercel.app)

* **⚙️ Live Backend API:** [https://eventforge-backend-wx28.onrender.com/api/events](https://www.google.com/search?q=https%3A%2F%2Feventforge-backend-wx28.onrender.com%2Fapi%2Fevents)

## 1. Project Overview

**EventForge** is a full-stack, multi-tenant event management and ticketing platform built for event organizers and attendees. Organizations can register with email OTP verification, create and customize events, configure ticket capacities, publish public event landing pages, and manage attendee bookings, while visitors can discover live events, register with atomic seat locking, receive scannable QR-coded boarding passes via email, and verify tickets anytime using a unique booking code.

## 2. Tech Stack & Architectural Rationale

| Layer | Technology | Reason for Choice | 
| ----- | ----- | ----- | 
| **Backend** | **Java 21 + Spring Boot 3.2** | Strong static typing, clean layered architecture (`Controller → Service → Repository`), and declarative `@Transactional` concurrency control for ticket inventory integrity. | 
| **Security & Auth** | **Spring Security + Stateless JWT (HMAC-SHA256)** | Enables decoupled cross-origin communication between Vercel (frontend) and Render (backend) without sticky sessions, while enforcing strict multi-tenant ownership checks via `SecurityContextHolder`. | 
| **Database** | **PostgreSQL 16 (Neon Serverless)** | Relational integrity across organizations, events, and bookings with ACID guarantees and fast indexed lookups. | 
| **Transactional Email & QR** | **Brevo HTTPS API + Google ZXing** | Cloud free-tier hosts (such as Render) restrict outbound SMTP ports (`25`/`465`/`587`). Integrating Brevo's HTTPS `RestClient` alongside ZXing QR PNG generation guarantees reliable OTP and HTML boarding-pass delivery in production. | 
| **Frontend** | **React 19 + Vite 8 + React Router 7 + Axios** | Fast SPA navigation, centralized Axios interceptors for automatic JWT attachment, and zero-config static CDN deployment on Vercel. | 
| **Containerization** | **Multi-Stage Docker + Nginx + Docker Compose** | Ensures reproducible builds and parity across local development, Docker Compose, and cloud container runtimes. | 

## 3. Test Credentials

A dedicated demo organizer account is pre-configured for evaluation (or you may register any email via **Join as Organizer** to test live Brevo OTP verification):

* **Live Application:** [https://event-forge-sable.vercel.app](https://www.google.com/search?q=https%3A%2F%2Fevent-forge-sable.vercel.app)

* **Organizer Email:** `demo.organizer@eventforge.test`

* **Organizer Password:** `Demo@12345`

* **Admin Account:** Not applicable (Platform Super-Admin module was intentionally excluded; see Section 6).

## 4. Database Schema & ER Diagram

```
+---------------------------+          +------------------------------------+          +---------------------------+
|       organizations       |          |               events               |          |         bookings          |
+---------------------------+          +------------------------------------+          +---------------------------+
| PK id (BIGSERIAL)         | 1      N | PK id (BIGSERIAL)                  | 1      N | PK id (BIGSERIAL)         |
|    name                   |--------->| FK organization_id                 |--------->| FK event_id               |
|    email (UNIQUE)         |          |    title                           |          |    booking_code (UNIQUE)  |
|    password_hash          |          |    description                     |          |    attendee_name          |
|    phone                  |          |    category (TECH/CONCERT/WORKSHOP)|          |    attendee_email         |
|    about                  |          |    event_date                      |          |    attendee_phone         |
|    email_verified (BOOL)  |          |    location / venue                |          |    quantity               |
|    otp_code               |          |    banner_url                      |          |    total_amount           |
|    otp_expires_at         |          |    ticket_price                    |          |    status (CONFIRMED)     |
|    created_at             |          |    total_seats                     |          |    created_at             |
+---------------------------+          |    available_seats                 |          +---------------------------+
                                       |    status (DRAFT / PUBLISHED)      |
                                       |    created_at                      |
                                       +------------------------------------+

```

### Key Schema Decisions

* **Multi-Tenant Isolation:** Every event belongs to an `organization_id`. All edit, publish, and participant-export endpoints extract the logged-in organization from the JWT `Principal` on the server rather than trusting client-supplied IDs.

* **Seat Concurrency Protection:** Ticket inventory counts (`total_seats` / `available_seats`) are validated and decremented inside `@Transactional` service methods to prevent overselling under concurrent bookings.

* **Instant Public Ticket Verification:** Each booking generates a unique, indexed code (`EVT-XXXXXX`) encoded into the attendee's QR boarding pass and queryable via the public `/lookup` ticket verification page.

## 5. Local Setup Instructions

### Prerequisites

* **Java 21+**

* **Node.js 20+** & **npm**

* **PostgreSQL 16** (or **Docker Desktop**)

### Option A: Run with Docker Compose (Recommended)

```
cp .env.example .env
# Update BREVO_API_KEY, BREVO_SENDER_EMAIL, and APP_JWT_SECRET in .env
docker compose up --build

```

* **Frontend:** `http://localhost:5173`

* **Backend API:** `http://localhost:8080/api`

### Option B: Run Backend & Frontend Manually

#### 1. Configure Environment Variables

Copy `.env.example` to `.env` in the repository root:

```
cp .env.example .env

```

| Variable | Description | Example | 
| ----- | ----- | ----- | 
| `DB_USERNAME` | PostgreSQL username | `postgres` | 
| `DB_PASSWORD` | PostgreSQL password | `postgres` | 
| `APP_JWT_SECRET` | Base64-encoded 256-bit HMAC secret | `openssl rand -base64 32` | 
| `BREVO_API_KEY` | Brevo transactional email API key | `xkeysib-...` | 
| `BREVO_SENDER_EMAIL` | Verified Brevo sender email address | `tickets@yourdomain.com` | 
| `BREVO_SENDER_NAME` | Email sender display name | `EventForge` | 

#### 2. Start the Spring Boot Backend

```
# Windows
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run

```

The API server starts on `http://localhost:8080`.

#### 3. Start the React Frontend

```
cd frontend
npm install
npm run dev

```

The web client starts on `http://localhost:5173`.

## 6. Features Completed, Skipped & Known Issues

### ✅ Completed Features

* **Organizer Authentication & Email OTP Verification:** Account signup with 6-digit time-bound OTP delivered via Brevo HTTPS API and stateless JWT login.

* **Multi-Tenant Organizer Hub & Ownership Enforcement:** Organizers manage their own events with strict backend JWT principal verification preventing cross-tenant access.

* **Event Creation, Customization & Publishing:** End-to-end event setup with category tagging (`Tech`, `Concert`, `Workshop`), ticket capacity configuration, draft/publish lifecycle, and public event pages.

* **Public Event Discovery:** Search and category-filtered public event feed for visitors.

* **Atomic Ticket Registration & QR Boarding Passes:** Seat availability checks, unique `EVT-XXXXXX` registration code generation, ZXing QR code generation, and automated HTML boarding-pass emails.

* **Public Ticket Verification & Attendee Management:** Public `/lookup` ticket verification by booking code and organizer-side participant tracking/export.

* **Full Cloud Deployment:** Production deployment across Vercel (Frontend), Render Docker Web Service (Backend), and Neon Serverless PostgreSQL.

### ⏭️ Skipped Features (Scope Trade-offs)

* **Super-Admin Moderation Panel:** Intentionally omitted to prioritize a bug-free, end-to-end organizer and attendee workflow within the 3-day build window.

* **Drag-and-Drop Page Reordering & Direct Cloud Image Uploads (S3/Cloudinary):** Used clean structured sections and direct image URLs to avoid external storage dependencies and focus on core booking logic.

* **Live Payment Gateway (Razorpay/Stripe):** Simulated instant booking confirmation so evaluators can complete ticket registrations without test card friction.

### ⚠️ Known Issues & Limitations

* **Render Free-Tier Cold Start:** Because the backend runs on Render's free tier, the container sleeps after 15 minutes of inactivity. The initial API request after an idle period takes \~30–45 seconds to wake up; subsequent requests respond in <300 ms.

* **Brevo Free-Tier Email Limit:** Outbound OTP and ticket confirmation emails are subject to Brevo's daily free-tier sending quota (300 emails/day).

## 7. Assumptions Made

1. **Verified Organizers Only:** Organizers must verify their email address via OTP before publishing events to ensure valid contact details for attendees.

2. **Public vs. Draft Visibility:** Only events marked `PUBLISHED` appear on the public Discover page; `DRAFT` events remain visible exclusively to their owning organization.

3. **Guest Checkout for Visitors:** Attendees do not need to create an account or password to register for events or look up tickets—their email and unique `EVT-XXXXXX` booking code act as their ticket credentials.

4. **Currency & Pricing:** Ticket prices are denominated in INR (`₹`), with `₹0` (free) events supported directly without payment prompts.

Developed by **Prashant Shukla** · [GitHub](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fprashant75700)