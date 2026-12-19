# PartTime — Part-Time Jobs Portal (Spring Cloud microservices)

A Zomato/Uber-style portal where students and job-seekers discover part-time jobs, view
details, and apply in under a minute. Employers post listings, review applicants and receive
an email when someone applies.

The backend is a **Spring Cloud microservice system**:

**React (Vite) · Java 21 · Spring Boot 3.3 · Spring Cloud 2023 · MySQL 8 · Eureka · Config Server · API Gateway · Mailpit**

---

## Architecture

```
                        React SPA (http://localhost:5173)
                                     │  /api/*
                                     ▼
                     ┌───────────────────────────────┐
                     │        api-gateway :8080      │  CORS + routing
                     └───────┬───────────┬───────────┘
                             │           │
          /api/auth, /api/admin      /api/jobs/**        /api/applications/**,
          /api/profile/**            /api/meta           /api/jobs/*/apply,
                             ▼           ▼               /api/jobs/*/applications
                     ┌─────────────┐ ┌─────────────┐    ┌──────────────────────┐
                     │ auth-service│ │ job-service │◄───│ application-service  │
                     │    :8081    │ │    :8082    │Feign│        :8083         │
                     └──────┬──────┘ └──────┬──────┘    └──────────┬───────────┘
                            │               │                      │
                    parttime_auth     parttime_job        parttime_application
                            └─────────── MySQL :3307 ──────────────┘

              config-server :8888  ── shared config ──► all services
              discovery-server :8761 (Eureka) ── registration + lb://
              mailpit :1025 / :8025 ── local email inbox
```

### Services

| Module | Port | Owns | Responsibility |
|--------|------|------|----------------|
| `discovery-server` | 8761 | — | Eureka service registry |
| `config-server` | 8888 | — | Spring Cloud Config (native `classpath:/config-repo`) |
| `api-gateway` | **8080** | — | Single entry point, CORS, path routing, `/api/health` |
| `auth-service` | 8081 | `parttime_auth.users`, `student_profiles`, `certificates` | Register/login, JWT issuance, `/auth/me`, admin users/stats, student profile + certificate uploads |
| `job-service` | 8082 | `parttime_job.jobs` | Job catalogue, search, posting, `/api/meta`, internal job lookup |
| `application-service` | 8083 | `parttime_application.applications`, `application_certificates` | Apply, status workflow, poster email, `/applications/me`, `/applications/received`, applicant certificate proxy |
| `common` | — | — | Shared JWT, `AuthUser`, CSRF/error defaults, Feign internal-token |

**No shared tables and no cross-schema foreign keys.** Each service owns its schema.
Services keep denormalized snapshots (`posterId/Name/Email` on jobs, job + poster +
applicant snapshots on applications, and the applicant's profile fields + certificate
metadata captured at apply time), so reads never need a distributed join. Uploaded
certificate files live on disk under `UPLOAD_DIR` (default `backend/uploads`, outside the DB).

Cross-service calls use **OpenFeign + Eureka** (`lb://service-name`):

- `application-service → job-service` — `GET /internal/jobs/{id}` (build snapshot, authorize poster)
- `application-service → auth-service` — `GET /internal/users/{id}/profile` (snapshot profile + certificates on apply) and `GET /internal/users/{id}/certificates/{certificateId}/file` (stream certificate for a recruiter download)
- `auth-service → job-service` and `auth-service → application-service` — `GET /internal/stats` (admin counters)

`/internal/**` is **never routed by the gateway** and requires the shared
`X-Internal-Token` header added by the common Feign interceptor.

---

## Features

- 🔍 Browse jobs with live search, city filter and category chips
- 🗂️ Job cards showing pay, shift, hours and location
- 📄 Job detail page with full description and contact info
- 🔐 Login/register with JWT + Spring Security (roles: `USER`, `POSTER`, `ADMIN`)
- ✅ One-click apply (duplicates blocked), status tracking
- 👤 Student profile: phone, city, education, skills, experience, availability, about + certificate uploads (PDF/PNG/JPG/WEBP/DOC/DOCX, 5 MB, up to 10)
- 📎 Applicants' profile snapshot + certificate downloads for the recruiter who owns the job
- 📊 Recruiter dashboard "Applicants" section across all of the poster's jobs
- 📧 Poster gets an email when someone applies ("…is willing to work")
- ➕ Posters create listings and move applicants `PENDING → SHORTLISTED → ACCEPTED/REJECTED`
- 🛠️ Admin dashboard: aggregate stats (users + jobs + applications) and enable/disable accounts
- 🍪 CSRF double-submit cookie (`XSRF-TOKEN` / `X-XSRF-TOKEN`), stateless JWT
- 🌱 12 sample jobs + demo accounts seeded on first run
- 🐳 Optional full-stack Docker Compose profile
- 📱 Responsive, mobile-first UI

---

## Project structure

```
parttime-jobs/
├── backend/                       # Maven multi-module parent
│   ├── README.md                  # backend setup, ports, database, troubleshooting
│   ├── pom.xml                    # Spring Boot + Spring Cloud BOM
│   ├── common/                    # JWT, AuthUser, error handler, internal token
│   ├── discovery-server/          # Eureka
│   ├── config-server/             # Config Server + src/main/resources/config-repo/
│   ├── api-gateway/               # Spring Cloud Gateway routes
│   ├── auth-service/
│   ├── job-service/
│   ├── application-service/
│   ├── Dockerfile                 # multi-stage build: Maven -> JRE (one image per service)
│   └── .dockerignore              # keeps target/, uploads/ out of Docker build context
├── backend-legacy/                # archived monolith (reference only, safe to delete)
├── frontend/                      # React (Vite) app - API paths unchanged
│   ├── README.md                  # frontend setup, routes, build, troubleshooting
│   └── src/api.js                 # JWT + CSRF client
├── .github/workflows/main.yaml    # GitHub Actions CI: backend tests/build + frontend build
├── render.yaml                    # Render Blueprint for the six backend services
├── docker-compose.yml             # MySQL + Mailpit (+ full stack under "stack" profile)
├── start-dev.bat                  # build + start everything on Windows
├── run-backend-demo.bat           # same, with in-memory H2 databases
├── run-backend.bat                # backend only, all 6 services in ONE window
├── run-backend.py                 # the Python script behind run-backend.bat
├── check-backend.bat              # health checks for every service
└── README.md
```

---

## Prerequisites

| Tool | Version | Check |
|------|---------|-------|
| Java | 21 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Node | 18+ | `node -v` |
| Docker Desktop | recent | `docker --version` |
| curl | built into Windows 10+ | `curl --version` |
| Python (optional) | 3.9+ | `python --version` — only for `run-backend.py` / `run-backend.bat` |

---

## Run it locally (Windows)

The easiest path is one command:

```bat
cd "C:\Users\DELL\Desktop\My Files\ML\parttime-jobs"
start-dev.bat
```

It will:

1. `mvn -DskipTests package` the whole backend
2. start MySQL (`3307`) + Mailpit (`8025`) in Docker and wait for MySQL
3. start **config-server → discovery-server → auth → job → application → gateway**, waiting for each
4. start the React dev server
5. open the app at **http://localhost:5173**

To try it without MySQL (in-memory H2, data resets on restart):

```bat
start-dev.bat demo
```

Six backend console windows stay open; close them to stop the services. Stop the containers with:

```bat
docker compose stop
```

### Backend only, in one terminal (no six windows)

If you would rather have every backend service in a single window (and start the React app
yourself with `start-frontend.bat`), use the Python launcher:

```bat
run-backend.bat                :: build + MySQL + Mailpit + all six services
run-backend.bat demo           :: in-memory H2 instead of MySQL
run-backend.bat --skip-build   :: reuse the jars already built (skip Maven)
```

Or call the script directly on any OS with Python 3.9+:

```bash
python run-backend.py            # add --demo and/or --skip-build as needed
```

All logs appear in that one window prefixed with the service name (`[auth-service] ...`).
It starts the services in the same order with the same health checks, stops early with a
clear message if a service port is already in use, and **Ctrl+C stops all six at once**.

### Manual start (any OS)

```bash
# 1. containers
docker compose up -d

# 2. build once
cd backend
mvn -DskipTests package

# 3. start in this order (separate terminals)
java -jar config-server/target/config-server-0.0.1-SNAPSHOT.jar
java -jar discovery-server/target/discovery-server-0.0.1-SNAPSHOT.jar

# MySQL profile (default):
java -jar auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
java -jar job-service/target/job-service-0.0.1-SNAPSHOT.jar
MAIL_ENABLED=true java -jar application-service/target/application-service-0.0.1-SNAPSHOT.jar

# ...or add --spring.profiles.active=demo to each of the three services for H2
java -Xmx256m -jar api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar

# 4. frontend
cd ../frontend
npm install
npm run dev
```

Open **http://localhost:5173**. Vite proxies `/api` to the gateway on `:8080`, so the
React code and API paths are unchanged from the monolith.

> Start order matters the first time. Config Server must be up before the services read
> their shared config, and Eureka must be up before Feign/gateway can resolve `lb://` names.
> `start-dev.bat` handles the waiting for you.

---

## Demo accounts

Seeded on a fresh `parttime_auth` database:

| Role | Email | Password |
|------|-------|----------|
| Job seeker | `student@parttime.local` | `Student@123` |
| Employer | `poster@parttime.local` | `Poster@123` |
| Admin | `admin@parttime.local` | `Admin@123` |

Register from `/register` as a job seeker or employer. `role: "ADMIN"` is rejected.

---

## Database

One MySQL container, **three schemas**:

| Schema | Table | Key columns |
|--------|-------|-------------|
| `parttime_auth` | `users` | `id`, `name`, `email` (unique), `password` (BCrypt), `role`, `enabled`, `created_at` |
| `parttime_auth` | `student_profiles` | `id`, `user_id` (unique), `phone`, `city`, `education`, `skills`, `experience`, `availability`, `about`, `updated_at` |
| `parttime_auth` | `certificates` | `id`, `user_id`, `title`, `issuer`, `issued_on`, `original_filename`, `stored_filename`, `content_type`, `size_bytes`, `uploaded_at` |
| `parttime_job` | `jobs` | `id`, `title`, `company`, `category`, `description`, `city`, `location`, `pay_amount`, `pay_type`, `hours_per_week`, `shift`, `contact_*`, `active`, `posted_at`, `poster_id`, `poster_name`, `poster_email` |
| `parttime_application` | `applications` | `id`, `job_id`, `job_title`, `job_company`, `poster_id/name/email`, `applicant_id/name`, `email`, `phone`, `message`, `applicant_city`, `applicant_education`, `applicant_skills`, `applicant_experience`, `applicant_availability`, `applicant_about`, `status`, `applied_at` |
| `parttime_application` | `application_certificates` | `id`, `application_id`, `certificate_id`, `title`, `issuer`, `issued_on`, `original_filename`, `content_type`, `size_bytes` |

Host port **3307** (container 3306), user `root`, password `root`. Tables are created by
Hibernate (`ddl-auto=update`); there are no migration files.

Certificate **file bytes** are not in MySQL. `auth-service` stores them under
`UPLOAD_DIR/certificates/` (default `backend/uploads/`, git-ignored); in Docker Compose this
is the `auth_uploads` volume. `application_certificates` only snapshots certificate metadata
at apply time. See `backend/README.md` for storage and backup notes.

```bat
REM list schemas
docker compose exec mysql mysql -uroot -proot -e "SHOW DATABASES;"

REM inspect each service's table
docker compose exec mysql mysql -uroot -proot parttime_auth -e "SELECT id,name,email,role,enabled FROM users;"
docker compose exec mysql mysql -uroot -proot parttime_job -e "SELECT id,title,poster_id,poster_email FROM jobs;"
docker compose exec mysql mysql -uroot -proot parttime_application -e "SELECT id,job_id,applicant_name,status FROM applications;"
```

---

## API

Everything goes through the gateway at **http://localhost:8080**.

| Method + path | Routed to | Access |
|---------------|-----------|--------|
| `GET /api/health` | gateway | public |
| `GET /api/auth/csrf` | auth-service | public |
| `POST /api/auth/register` | auth-service | public |
| `POST /api/auth/login` | auth-service | public |
| `GET /api/auth/me` | auth-service | authenticated |
| `GET /api/admin/users` | auth-service | `ADMIN` |
| `GET /api/admin/stats` | auth-service | `ADMIN` |
| `PATCH /api/admin/users/{id}/enabled?enabled=` | auth-service | `ADMIN` |
| `GET /api/profile` | auth-service | `USER` |
| `PUT /api/profile` | auth-service | `USER` |
| `POST /api/profile/certificates` (multipart: `file`, `title`, optional `issuer`, `issuedOn`) | auth-service | `USER` |
| `DELETE /api/profile/certificates/{id}` | auth-service | `USER` |
| `GET /api/profile/certificates/{id}/file` | auth-service | owner `USER` |
| `GET /api/meta` | job-service | public |
| `GET /api/jobs` (`?q=&category=&city=`) | job-service | public |
| `GET /api/jobs/{id}` | job-service | public |
| `POST /api/jobs` | job-service | `POSTER`, `ADMIN` |
| `GET /api/jobs/mine` | job-service | `POSTER`, `ADMIN` |
| `POST /api/jobs/{id}/apply` | **application-service** | `USER` |
| `GET /api/jobs/{id}/applications` | **application-service** | owner `POSTER`, `ADMIN` |
| `GET /api/applications/me` | application-service | authenticated |
| `GET /api/applications/received` | application-service | `POSTER` (own jobs), `ADMIN` (all) |
| `GET /api/applications/{id}/certificates/{certificateId}` | application-service | owner `POSTER`, `ADMIN`, or the applicant |
| `PATCH /api/applications/{id}/status` | application-service | owner `POSTER`, `ADMIN` |

The two `/api/jobs/{id}/...` application routes are declared **before** the generic
`/api/jobs/**` route in `api-gateway/src/main/resources/application.yml`.

### Example

```bat
curl -c cookies.txt http://localhost:8080/api/auth/csrf
curl -b cookies.txt -c cookies.txt -H "Content-Type: application/json" ^
  -d "{\"email\":\"student@parttime.local\",\"password\":\"Student@123\"}" ^
  http://localhost:8080/api/auth/login
```

---

## Auth and security

- **JWT (HS256)** includes `sub` (email), `uid`, `role`, `name`, `iat`, `exp`.
- Every servlet service validates the token **locally** with the shared secret from
  `config-repo/application.yml`; only `auth-service` touches the users table.
- **CSRF**: double-submit cookie `XSRF-TOKEN` (path `/`) + `X-XSRF-TOKEN` header on
  POST/PATCH/DELETE. The cookie is accepted by every service, so the React client is unchanged.
  A stale pair returns 403 with `"code":"CSRF"` (the SPA refreshes and retries once); a role
  failure returns `"code":"FORBIDDEN"`. `/api/auth/csrf` is served with `Cache-Control: no-store`.
- **Cross-site deployment (Render)**: when the SPA and API are on different sites, set
  `CSRF_COOKIE_SAME_SITE=None` and `CSRF_COOKIE_SECURE=true` on auth/job/application services
  so browsers send the CSRF cookie on credentialed cross-origin calls. Local development keeps
  the default `Lax` cookie over HTTP.
- **CORS** is configured once at the gateway (`CORS_ORIGINS`).
- **Internal endpoints** require `X-Internal-Token` and are not exposed by the gateway.

### Trade-off: token revocation

Disabling a user in `auth-service` is rejected there immediately (its `ActiveUserFilter`
re-reads the database). `job-service` and `application-service` cannot see the users table, so
an already-issued JWT keeps working there until it expires. Keep
`JWT_EXPIRATION_MINUTES` short, or add a token-version check for strict revocation.

---

## Email notifications

When a `USER` applies, `application-service`:

1. saves the application,
2. publishes an application event,
3. **after the transaction commits**, sends the poster an email asynchronously.

The apply response is never blocked by SMTP, and a mail failure only logs an error.

| Field | Value |
|-------|-------|
| To | `posterEmail` snapshot (falls back to the job's contact email) |
| Reply-To | applicant's email |
| Subject | `New applicant for "<job>": <name> is willing to work` |
| Body | applicant name/email/phone/message + **Review application** link |

### Mailpit (default)

`start-dev.bat` enables mail automatically. Open **http://localhost:8025** after applying.
The application-service log also prints `Sent application email for job … to …`.

If `MAIL_ENABLED` is not set, the log shows:

```
[mail disabled] New application for "…" would notify poster@parttime.local (applicant: …)
```

### Real SMTP (Gmail example)

Use an app password, not your normal password:

```bat
set MAIL_ENABLED=true
set MAIL_HOST=smtp.gmail.com
set MAIL_PORT=587
set MAIL_USERNAME=you@gmail.com
set MAIL_PASSWORD=your-app-password
set MAIL_FROM=you@gmail.com
set MAIL_SMTP_AUTH=true
set MAIL_STARTTLS=true
```

SendGrid/SES/Mailgun work the same way with their SMTP host/port/credentials.

---

## Configuration

Shared values live in `backend/config-server/src/main/resources/config-repo/application.yml`.
Each service also keeps a complete local `application.yml` so it can boot if Config Server is
temporarily unavailable.

| Env var | Default | Purpose |
|---------|---------|---------|
| `PORT` | per service (`8080` gateway, `8081` auth, `8082` job, `8083` application, `8761` Eureka, `8888` config) | Port the service listens on. Render sets `PORT=10000`, so all services listen there |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | Config Server address (`optional:` import) |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Eureka registry |
| `EUREKA_HOSTNAME` | `localhost` | Hostname registered in Eureka (Docker/Render sets the service name) |
| `DB_URL` | `jdbc:mysql://localhost:3307/parttime_<service>?...` | Per-service schema |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | MySQL credentials |
| `JWT_SECRET` | dev-only placeholder | HS256 key, **32+ bytes in production** |
| `JWT_EXPIRATION_MINUTES` | `1440` | Token lifetime |
| `INTERNAL_TOKEN` | dev-only placeholder | Shared `X-Internal-Token` for `/internal/**` |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Gateway CORS |
| `CSRF_COOKIE_SAME_SITE` | `Lax` | CSRF cookie `SameSite`; use `None` with `Secure=true` when frontend and API are different sites (Render) |
| `CSRF_COOKIE_SECURE` | `false` | Mark the CSRF cookie `Secure` (HTTPS only) |
| `UPLOAD_DIR` | `uploads` (relative to `backend/`) | Where uploaded certificates are stored |
| `MAX_CERTIFICATE_BYTES` | `5242880` (5 MB) | Per-file certificate size limit |
| `MAX_CERTIFICATES_PER_USER` | `10` | Certificates allowed per student |
| `SEED_DEMO_DATA` | `true` | Seed demo accounts + 12 jobs |
| `MAIL_ENABLED` | `false` | Send real email |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | SMTP (Mailpit defaults) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `MAIL_FROM` | `no-reply@parttime.local` | From address |
| `MAIL_SMTP_AUTH` / `MAIL_STARTTLS` | `false` | Provider auth/TLS |
| `FRONTEND_URL` | `http://localhost:5173` | Email's "Review application" link |

---

## Docker (whole stack)

```bat
docker compose --profile stack up -d --build
```

Each service image is built from source by the multi-stage `backend/Dockerfile` (Maven build
stage -> JRE runtime stage), so you do **not** need to run `mvn package` on the host first. The
first build is slower because Maven dependencies are downloaded inside the image.

The gateway is published on **8080**, Eureka on **8761**, Config Server on **8888**, and
Mailpit on **8025**. Containers register in Eureka with `EUREKA_HOSTNAME=<service-name>`, so
`lb://` resolves inside the Compose network. A plain `docker compose up -d` still starts only
MySQL + Mailpit for local development.

---

## Deploy on Render

The repo is ready for Render with a root-level **`render.yaml` Blueprint** (backend) plus the
existing React app deployed as a Render **Static Site**. See `backend/README.md` section 12 for
the complete walkthrough and troubleshooting; the short version:

1. **Create a MySQL database** (external managed MySQL, e.g. Aiven, Railway, Clever Cloud or
   TiDB Cloud — Render does not provide managed MySQL). Create the three schemas
   `parttime_auth`, `parttime_job`, `parttime_application` if your provider does not allow
   `createDatabaseIfNotExist=true`. Note the JDBC URLs for each schema.
2. **Push branch `first-deployment`** (or merge it into `main` first and change the `branch:`
   lines in `render.yaml` to `main`). In Render: **New → Blueprint** → select this repo and
   branch `first-deployment`. Render reads `render.yaml` and creates:
   - private services: `parttime-discovery-server`, `parttime-config-server`,
     `parttime-auth-service` (with a persistent disk at `/var/data`),
     `parttime-job-service`, `parttime-application-service`;
   - one public web service: `parttime-api-gateway`.
3. **Fill the `sync: false` values** Render asks for during Blueprint creation:
   `DB_USERNAME`, `DB_PASSWORD`, three `DB_URL`s (one per schema), `CORS_ORIGINS` (your frontend
   origin, e.g. `https://your-frontend.onrender.com`, **no trailing slash**) and `FRONTEND_URL`
   (same frontend URL). `JWT_SECRET` and `INTERNAL_TOKEN` are generated by Render automatically.
4. **Point the frontend at the gateway.** On your Render Static Site open **Environment** and
   set `VITE_API_URL=https://<parttime-api-gateway>.onrender.com/api` (use the actual gateway
   URL from the Render dashboard), then trigger **Manual Deploy → Clear build cache & deploy**.
   Keep the SPA rewrite `/*` → `/index.html` and publish directory `dist` (root directory
   `frontend`, build command `npm ci && npm run build`).
5. **Verify.** Open `https://<parttime-api-gateway>.onrender.com/api/health`; it should return
   `{"status":"ok",...}`. Private services take a minute to register in Eureka; the first API
   call after a cold start can briefly return `503`, so reload after a few seconds.

Notes:

- All backend services listen on Render's `PORT` (default `10000`); internal URLs in
  `render.yaml` use `:10000` and service names must match those env vars.
- Cross-site CSRF is already configured for you: `CSRF_COOKIE_SAME_SITE=None` and
  `CSRF_COOKIE_SECURE=true` on the three servlet services, and `CORS_ORIGINS` on the gateway.
- `SEED_DEMO_DATA=false` by default on Render. To load the demo accounts/jobs for a showcase,
  temporarily set it to `"true"` on **both** `parttime-auth-service` and `parttime-job-service`
  and redeploy. Remember the demo accounts have public passwords such as `Admin@123` — turn
  demo seeding off again after testing.
- Uploaded certificates are stored on the `parttime-auth-uploads` disk mounted at `/var/data`
  (`UPLOAD_DIR=/var/data/uploads`), so they survive redeploys.
- Cost note: Render's free tier does not include private services or persistent disks; the five
  private services use `plan: starter`, while the gateway uses `plan: free` (it sleeps when idle).
  Check Render's current pricing before syncing; an external MySQL instance may also cost money.

---

## Build and verify

```bash
cd backend
mvn -DskipTests package        # builds all 7 modules
```

The 26-check integration script exercised public endpoints, all three logins, role
enforcement, create/apply/status flow, admin stats, CSRF rejection, registration and immediate
disabled-account revocation **through the gateway**; all checks passed. For a quick live check
without any scripts, run `check-backend.bat` while the stack is up.

---

## Troubleshooting

| Symptom | Cause / fix |
|---------|-------------|
| `503` from the gateway | Service not registered yet, or Eureka cache cold. Check http://localhost:8761 and wait a few seconds. |
| `502` + "downstream service could not complete" | A Feign call failed. Check that `job-service`/`application-service` are up and `/internal/**` returns 403 only without `X-Internal-Token`. |
| Service exits at startup | Config Server not up (if you rely on it) or port already in use. Check its console window. |
| `Unknown database` | Start the service once; `createDatabaseIfNotExist=true` creates its schema. |
| Empty catalogue | Look for `Seeded 12 demo jobs` in the job-service log; ensure `SEED_DEMO_DATA` is not false. |
| `'vite' is not recognized` | Delete `frontend/node_modules` and run `npm install` again. |
| Admin stats show 0 jobs/applications | Feign could not reach the other services. The dashboard intentionally degrades to 0; check their logs. |
| Email not in Mailpit | `MAIL_ENABLED` must be `true` for `application-service`, and Mailpit must be running. |

---

## Note on `backend-legacy/`

The original single-application backend is kept in `backend-legacy/` only as a reference.
Nothing in the running stack uses it, and it is safe to delete.
