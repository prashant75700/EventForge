<div align="center">

# 🎟️ EventForge

**Curated Event Management, Seat Inventory & QR Boarding-Pass Ticketing Platform**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-20232A?style=for-the-badge&logo=react&logoColor=61DAFB)](https://react.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

*Publish events, verify organizers via 6-digit email OTP, manage real-time seat capacity, and deliver scannable QR boarding passes directly to attendees' inboxes.*

</div>

---

## ✨ Key Features

- **🔐 Stateless JWT Auth & Email OTP Verification:** Organizers register with instant 6-digit OTP verification powered by Brevo's HTTPS transactional API, backed by Spring Security and HMAC-SHA256 JWT tokens.
- **📅 Organizer Event Lifecycle:** Create, edit, publish, and manage events across categories (*Tech, Concert, Workshop*) with real-time seat inventory tracking and ownership-enforced dashboards.
- **🎫 Instant Ticket Booking & QR Boarding Passes:** Attendees book seats with atomic inventory deduction, generate unique booking codes (`EVT-XXXXXX`), and receive HTML boarding-pass emails with embedded ZXing QR code PNGs.
- **🔍 Public Ticket Lookup:** Dedicated ticket verification portal allowing attendees and gate staff to retrieve booking details anytime using a booking code.
- **🐳 Production-Ready Containerization:** Multi-stage Docker builds, Nginx reverse proxy with SPA fallback routing, Docker Compose orchestration, and cloud deployment support across Vercel, Render, and Neon.

---

## 🛠️ Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21 (source 17), Spring Boot 3.2, Spring Security (JWT), Spring Data JPA, Hibernate |
| **Database** | PostgreSQL 16 (Local, Docker, or Neon Serverless Postgres) |
| **Email & QR Engine** | Brevo Transactional HTTPS API (`RestClient`), Google ZXing (`core` & `javase`) |
| **Frontend** | React 19, Vite 8, React Router 7, Axios |
| **Testing** | JUnit 5, Mockito, Spring Security Test |
| **DevOps & Cloud** | Multi-stage Dockerfiles, Nginx, Docker Compose, Render, Vercel |

---

## 🏗️ System Architecture

```text
┌──────────────────────┐         HTTPS (REST / JWT)         ┌──────────────────────────────┐
│   React + Vite SPA   │ ─────────────────────────────────► │   Spring Boot 3.2 API        │
│  (Vercel / Nginx)    │ ◄───────────────────────────────── │   (Render / Docker :8080)    │
└──────────────────────┘               JSON                 └──────────────┬───────────────┘
                                                                           │
                                                   ┌───────────────────────┴───────────────────────┐
                                                   ▼                                               ▼
                                    ┌──────────────────────────────┐                ┌──────────────────────────────┐