# Smart Clinic Appointment & Queue Management System

Spring Boot REST API with a simple web UI for booking clinic appointments.

## Features
- Patient sign-up, doctor registration (admin only)
- JWT login with roles: ADMIN, DOCTOR, PATIENT
- Doctor availability and automatic time slots
- Double-booking prevention (database constraint plus row locking)
- Automatic queue numbers per doctor per day
- Cancel and complete appointments
- Role-based dashboards

## Tech stack
Java, Spring Boot 4, Spring Security (JWT), Spring Data JPA, MySQL, HTML/CSS/JS

## Setup
1. Install Java 17+ and MySQL 8.
2. Copy `local.properties.example` to `local.properties` and fill in your MySQL password and a JWT secret (32+ characters).
3. Run `ClinicApplication` (or `mvnw spring-boot:run`).
4. Open http://localhost:8080

Default admin: `admin@clinic.com` / `admin123` (change this in real use).

## Tests
`mvnw test` runs 12 integration tests, including a simultaneous-booking test.

## Main API endpoints
| Method | Endpoint | Who |
|---|---|---|
| POST | /api/auth/login | Public |
| POST | /api/auth/register/patient | Public |
| POST | /api/auth/register/doctor | Admin |
| GET | /api/doctors/{id}/slots?date= | Logged in |
| POST | /api/doctors/{id}/availability | Doctor, Admin |
| POST | /api/appointments | Patient, Admin |
| PUT | /api/appointments/{id}/cancel | Owner, Doctor, Admin |
| GET | /api/appointments/queue?doctorId=&date= | Doctor, Admin |

## Structure
controller -> service -> repository -> MySQL
## Screenshots

### Login
![Login](docs/screenshots/login.png)

### Patient booking
![Patient booking](docs/screenshots/patient-booking.png)

### Doctor queue
![Doctor queue](docs/screenshots/doctor-queue.png)

### Admin dashboard
![Admin dashboard](docs/screenshots/admin.png)

### Tests
![Tests passing](docs/screenshots/tests.png)