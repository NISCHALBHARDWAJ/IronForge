# Iron Forge Vitalify: An AI-Powered Fitness Coach and Lifestyle Management System

A responsive gym website: a static HTML/CSS/JS frontend talking to a **Java (Spring Boot)** REST API backend, in place of the Node.js/Express version in the original brief.

```
gym-website/
├── frontend/
│   ├── index.html      Sections: hero, plans, trainers, programs, gallery, testimonials, booking, contact
│   ├── style.css        Dark "iron & ember" design system, responsive to mobile
│   └── script.js         Loads content from the API, submits the two forms, mobile nav
│
└── backend/              Java 17 + Spring Boot 3 (Maven)
    ├── pom.xml
    └── src/main/java/com/gym/
        ├── GymApplication.java
        ├── config/WebConfig.java          CORS so the frontend can call the API
        ├── model/ContactMessage.java      JPA entity
        ├── model/Booking.java              JPA entity
        ├── repository/ContactRepository.java
        ├── repository/BookingRepository.java
        └── controller/
            ├── ContactController.java      GET/POST /api/contact
            ├── BookingController.java      GET/POST /api/booking
            ├── TrainerController.java      GET /api/trainers
            └── ProgramController.java      GET /api/programs, /api/plans
```

## Run the backend

Requires Java 17+ and Maven.

```bash
cd backend
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. It uses an in-memory H2 database (data resets on restart) — swap the four `spring.datasource.*` lines in `application.properties` for MySQL/Postgres credentials when you're ready to persist data.

Endpoints:

| Method | Path             | Purpose                          |
|--------|------------------|-----------------------------------|
| GET    | `/api/plans`     | Membership plans                  |
| GET    | `/api/trainers`  | Trainer roster                    |
| GET    | `/api/programs`  | Workout programs                  |
| GET    | `/api/contact`   | List submitted contact messages   |
| POST   | `/api/contact`   | Submit the contact form           |
| GET    | `/api/booking`   | List free-trial bookings          |
| POST   | `/api/booking`   | Book a free trial session         |

## Run the frontend

It's static — no build step. Either:

- Open `frontend/index.html` directly in a browser, or
- Serve it (recommended, avoids some browser CORS/file quirks):
  ```bash
  cd frontend
  python3 -m http.server 5500
  ```
  then visit `http://localhost:5500`.

If the backend isn't running, the plans/trainers/programs sections still render using built-in sample data in `script.js`, and the two forms will show a friendly error telling you to start the backend.

## Where to go from here

- Swap H2 for MySQL/Postgres and point `application.properties` at it for real persistence.
- Add Spring Security + JWT if you want an admin login to view bookings/messages.
- Move the trainer/program lists from static Java data into their own JPA entities once you need to edit them without redeploying.
- Deploy the backend to Render/Railway and the frontend to Vercel/Netlify, pointing `API_BASE` in `script.js` at the deployed backend URL.

---

## Authentication (added)

The backend now has real member accounts using **Spring Security + JWT**.

- `POST /api/auth/register` — create an account (name, email, password ≥ 8 chars). Returns a JWT.
- `POST /api/auth/login` — log in with email + password. Returns a JWT.
- `GET /api/me` — the logged-in user's profile (requires `Authorization: Bearer <token>`).
- `GET /api/me/bookings` — the logged-in user's own free-trial bookings.

Passwords are hashed with BCrypt before being stored — the raw password is never saved.

**A default admin account is seeded automatically** on first startup:
```
email:    admin@ironforge.com
password: admin1234
```
Change this before deploying anywhere real (see `GymApplication.java`, `seedAdmin`).

**What changed for existing endpoints:** `GET /api/contact` and `GET /api/booking` (the "list everything" endpoints) now require a logged-in user's token — no longer open to anyone visiting the URL directly. Everything else (plans, trainers, programs, and submitting the two forms) is still public, exactly as before.

**Frontend pages added:**
- `login.html` / `register.html` — auth forms
- `account.html` — protected page showing the member's profile and their own bookings (redirects to login if not authenticated)
- `auth.js` — shared helpers: stores the JWT in `localStorage`, attaches it to requests, and swaps the nav between "Log In / Sign Up" and "Name / Log Out"

**Trying it out:** register a new account on `register.html`, book a free trial on the home page using the *same email*, then visit `account.html` — your booking should show up there.

**Security note for later:** storing the JWT in `localStorage` (as done here) is the simplest approach for a student project but is vulnerable to XSS in production — a good follow-up improvement is moving to an httpOnly cookie instead.

---

## Admin Dashboard (added)

Visit `admin.html` while logged in as an admin (default seeded account: `admin@ironforge.com` / `admin1234`) to:
- See summary counts (bookings, messages, trainers, programs)
- View and delete bookings and contact messages
- Add and delete trainers

All `/api/admin/**` endpoints require `ROLE_ADMIN` — a regular member's token gets a 403 if they try to call them directly.

## Trainers, Programs & Plans are now in the database (added)

These used to be hardcoded Java lists. They're now real JPA entities (`Trainer`, `Program`, `Plan`) stored in the database, seeded with the original starter data on first run only. Add/remove them going forward through the admin dashboard (trainers) or directly via the repositories (programs/plans — dashboard support for those can be added the same way `AdminController` already does it for trainers).

## Real database — MySQL (added, optional)

The project still runs on H2 by default with **zero setup** — nothing changes for local testing. To switch to MySQL once it's installed:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Fill in your real credentials first in `application-mysql.properties`. See that file's comments for the one-time `CREATE DATABASE gymdb;` step.

## Deployment (added)

See `DEPLOYMENT.md` for the full walkthrough — getting this project onto a real public URL using Render (backend) and Vercel/Netlify (frontend), both free tiers.

The frontend now reads its backend URL from one place: `frontend/config.js`. Change it there once when you deploy — no need to touch `script.js` or `auth.js`.

## Tests (added)

Run with:
```bash
cd backend
mvn test
```
Covers: registration, duplicate-email rejection, login success/failure, and that public vs admin-only endpoints are correctly open/restricted.

---

## Email Notifications (added)

The backend now sends real emails via Gmail SMTP:
- **Welcome email** — sent automatically right after someone registers.
- **New sign-in alert** — sent on every login (toggle with `app.mail.login-alerts-enabled` in `application.properties`).

### One-time setup (required before this works)

1. On the Gmail account you want to send FROM, turn on **2-Step Verification** (Google Account → Security).
2. Generate an **App Password**: Google Account → Security → App Passwords → create one (name it anything, e.g. "Iron Forge Backend"). Copy the 16-character password shown.
3. Open `backend/src/main/resources/application.properties` and fill in:
   ```properties
   spring.mail.username=your_real_gmail_address@gmail.com
   spring.mail.password=your16charapppassword
   ```
   **Important:** use the App Password from step 2, NOT your normal Gmail login password.
4. Restart the backend.

### What happens if you skip this setup

Nothing breaks — registration and login still work normally. `EmailService` catches any email-sending failure and just logs a warning in the console (e.g. `Could not send email to ...: Authentication failed`), so placeholder credentials won't crash your app; emails just silently won't send until you fill in real ones.

**Heads up:** since this sends through your real Gmail account, every test signup/login during development will trigger a real email from your inbox. That's expected — for a resume demo you'd typically show this working live rather than worry about email volume.
