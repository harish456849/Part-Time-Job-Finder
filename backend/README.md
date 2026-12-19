# Backend — the server (Spring Cloud microservices)

This folder is the server side of the portal. Instead of one big program, it is **six small
programs plus a shared library**. Each program does one job, runs on its own port, and owns its
own database schema.

In plain words:

- **auth-service** — who you are: register, login, JWT, user admin.
- **job-service** — the job board: listings, search, filters.
- **application-service** — applying: who applied, status changes, email to the poster.
- **api-gateway** — the front door: every browser request arrives here and is forwarded.
- **discovery-server** (Eureka) — the phone book: who is running and at which address.
- **config-server** — the shared notebook: settings every service reads.
- **common** — not a program; code shared by the services (JWT, errors, internal-token helper).

You never talk to ports 8081–8083 from a browser. You talk to **8080** and it routes.

```
          React / curl
               │
               ▼
        api-gateway :8080
        ┌──────┼────────────┐
        ▼      ▼            ▼
  auth :8081  job :8082  application :8083
  parttime_auth  parttime_job  parttime_application
        └──── MySQL :3307 (one container, three schemas) ────┘

  config-server :8888  →  shared config for every service
  discovery-server :8761 (Eureka)  →  service lookup for lb:// routes
```

---

## 1. What you need on your machine

| Tool | Version | Check it | Why |
|------|---------|----------|-----|
| JDK | **21** | `java -version` | Spring Boot 3.3 requires 21 in this project |
| Maven | 3.9+ | `mvn -v` | builds all modules |
| Docker Desktop | recent | `docker --version` | runs MySQL and Mailpit |
| curl | built into Windows 10+ | `curl --version` | health checks (optional) |
| Python 3 (optional) | 3.9+ | `python --version` | only for `run-backend.py` / `run-backend.bat` |

Notes:

- `java -version` must print **21**. If it prints 17 or 8, the build fails with a clear error.
- On Windows, install Docker Desktop and wait until it says **Engine running**; otherwise
  `docker compose` fails with a pipe error.
- 8 GB of RAM is comfortable. 6 services × ~350 MB, plus MySQL, is about 3 GB.

---

## 2. Fastest start (Windows, one command)

From the **project root** (the folder above this one):

```bat
cd /d "C:\Users\DELL\Desktop\My Files\ML\parttime-jobs"
start-dev.bat
```

That script performs, in order:

1. `mvn -DskipTests package` for all modules (30–60 s the first time).
2. `docker compose up -d` for MySQL (port **3307**) and Mailpit (web inbox **8025**), then waits
   until MySQL reports `healthy`.
3. Starts the services **in the required order**, waiting for each to answer its health check:
   `config-server → discovery-server → auth-service → job-service → application-service → api-gateway`.
4. Starts the React dev server in `frontend/`.
5. Prints the URLs.

Expect **six black console windows** (one per service). Each ends with a line like
`Started AuthServiceApplication in 12.4 seconds`. Keep them open while you use the app; closing a
window stops that service.

| Where | URL |
|-------|-----|
| Website | <http://localhost:5173> |
| API | <http://localhost:8080/api> |
| Mail inbox (Mailpit) | <http://localhost:8025> |
| Eureka dashboard | <http://localhost:8761> |
| Config Server | <http://localhost:8888/job-service/default> |

Stop everything: close the six windows (or `Ctrl+C` in each), then

```bat
docker compose stop
```

### One terminal instead of six windows (optional, Python 3.9+)

`run-backend.py` in the project root performs the same backend steps as `start-dev.bat`
without opening separate console windows. On Windows, double-click or run:

```bat
run-backend.bat                :: build + MySQL + Mailpit + all six services
run-backend.bat demo           :: in-memory H2 instead of MySQL
run-backend.bat --skip-build   :: reuse existing jars, skip Maven
```

Or call the script directly on any OS:

```bash
python run-backend.py            # add --demo and/or --skip-build as needed
```

What you get:

- All six services' logs stream into **this one window**, each line prefixed with the service
  name (e.g. `[auth-service] Started AuthServiceApplication in 9.8 seconds`), coloured when
  the terminal supports it.
- The same build, containers, start order and health checks as `start-dev.bat`.
- A clear error, with the port number, if a service is already running (no cryptic Maven
  "jar is locked" failure).
- If any service crashes later, the script says which one, shows its last log lines and stops
  the rest.
- **`Ctrl+C` stops all six services at once.** Containers keep running; stop them with
  `docker compose stop`.

It starts the backend only — run the frontend separately with `start-frontend.bat` (or
`npm run dev` in `frontend/`). Python is needed only for this launcher; the services still
need Java 21, Maven and Docker.

---

## 3. Manual start, step by step (Windows, macOS, Linux)

Use this when you want logs in your own terminal, or on a machine without the `.bat` files.

### Step 1 — Start MySQL and Mailpit

```bash
# from the project root (the folder with docker-compose.yml)
docker compose up -d
docker compose ps          # wait until parttime-mysql says (healthy)
```

MySQL publishes **3307** on your machine (container port 3306). Mailpit publishes **1025** (SMTP)
and **8025** (web inbox). Nothing else is exposed.

### Step 2 — Build once

```bash
cd backend
mvn -DskipTests package
```

You get one runnable jar per module in `<module>/target/`. `-DskipTests` is only a speed-up;
there are currently no automated tests, so it changes nothing else.

### Step 3 — Start the services, in this order

Open a separate terminal per command (or use `&` / `Start-Process`), and keep them running.

```bash
# 1. config-server — serves backend/config-server/src/main/resources/config-repo
java -jar config-server/target/config-server-0.0.1-SNAPSHOT.jar

# 2. discovery-server (Eureka) — must be up before anything registers or uses lb://
java -jar discovery-server/target/discovery-server-0.0.1-SNAPSHOT.jar

# 3. the three data services
java -jar auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
java -jar job-service/target/job-service-0.0.1-SNAPSHOT.jar
MAIL_ENABLED=true java -jar application-service/target/application-service-0.0.1-SNAPSHOT.jar

# 4. the gateway — start last so its routes can resolve service names
java -jar api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar
```

**Why this order?** Config Server must be reachable before the others read shared settings
(they tolerate it being down, but start it anyway). Eureka must be up before the gateway and
Feign clients can translate `lb://job-service` into a real address. The gateway goes last so its
first route lookups succeed.

Windows note: `MAIL_ENABLED=true java -jar ...` is bash syntax. In `cmd.exe` use two commands:

```bat
set MAIL_ENABLED=true
java -jar application-service\target\application-service-0.0.1-SNAPSHOT.jar
```

### Step 4 — Start the frontend

```bash
cd ../frontend
npm install        # first time only
npm run dev
```

Open <http://localhost:5173>.

---

## 4. Demo mode — no MySQL needed

For a quick demo or a machine without Docker MySQL, run the three data services with the `demo`
profile. Each uses an in-memory H2 database; **all data resets on restart**.

```bat
:: Windows, project root
start-dev.bat demo
```

```bash
# manual equivalent
java -jar auth-service/target/auth-service-0.0.1-SNAPSHOT.jar        --spring.profiles.active=demo
java -jar job-service/target/job-service-0.0.1-SNAPSHOT.jar          --spring.profiles.active=demo
MAIL_ENABLED=true java -jar application-service/target/application-service-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

Demo accounts and the sample jobs are re-seeded on every start, so you always get a working app.
Uploaded certificates are the exception: the demo profile only swaps MySQL for in-memory H2
databases, so upload files still go to `UPLOAD_DIR` (default `backend/uploads/`) and survive a
restart — though the matching database rows are reset, so those files are orphaned.

---

## 5. "Is it working?" — the checklist

Run `check-backend.bat` from the project root (it curls all of these), or open them manually.
Every one should return **200**.

| URL | Expected body |
|-----|---------------|
| <http://localhost:8080/api/health> | `{"status":"ok","service":"api-gateway",...}` |
| <http://localhost:8081/api/health> | `{"service":"auth-service","status":"ok"}` |
| <http://localhost:8082/api/health> | `{"service":"job-service","status":"ok"}` |
| <http://localhost:8083/api/health> | `{"status":"ok","service":"application-service"}` |
| <http://localhost:8761/actuator/health> | `{"status":"UP"}` |
| <http://localhost:8888/actuator/health> | `{"status":"UP"}` |
| <http://localhost:8080/api/jobs> | a JSON array of jobs (12 on a fresh database) |
| <http://localhost:8080/api/meta> | `categories`, `cities`, `payTypes`, `shifts` |

Also check <http://localhost:8761> — `AUTH-SERVICE`, `JOB-SERVICE`, `APPLICATION-SERVICE` and
`API-GATEWAY` should appear under **Instances currently registered with Eureka**.

> Do not open <http://localhost:8080> in a browser. The gateway has no homepage; `/` returns 404
> and that is normal. The website is on **5173**.

### Demo accounts (seeded on a fresh auth database)

| Role | Email | Password |
|------|-------|----------|
| Job seeker (`USER`) | `student@parttime.local` | `Student@123` |
| Employer (`POSTER`) | `poster@parttime.local` | `Poster@123` |
| Admin (`ADMIN`) | `admin@parttime.local` | `Admin@123` |

E-mail addresses are stored **lower-case** (`qa.studentE@…` becomes `qa.studente@…`).
`ADMIN` cannot be chosen at registration.

---

## 6. Ports

| Port | Service | Exposed to |
|------|---------|-----------|
| **8080** | api-gateway | browser / frontend |
| 8081 | auth-service | gateway + you, for debugging |
| 8082 | job-service | gateway, application-service (`/internal`), you |
| 8083 | application-service | gateway, auth-service (`/internal`), you |
| 8761 | discovery-server (Eureka) | all services + dashboard |
| 8888 | config-server | all services + you |
| **3307** | MySQL | your machine (container 3306) |
| 1025 / **8025** | Mailpit SMTP / web inbox | your machine |
| 5173 | React dev server | your machine |

Only the gateway (`8080`) is meant to be public in production. Everything else should stay on
the private network.

---

## 7. Configuration

There are **two layers**, and both ship with working defaults:

1. `config-server/src/main/resources/config-repo/application.yml` — the shared block (JWT secret,
   internal token, Eureka address, CORS origins) served to every service.
2. Each service's own `src/main/resources/application.yml` — port, datasource URL, mail, and a
   copy of the same defaults, so a service still boots when Config Server is down.

**Environment variables override both.** That is the normal way to change something without
rebuilding.

```bat
:: cmd.exe — applies to the rest of this window only
set JWT_SECRET=some-long-random-value-at-least-32-bytes
set DB_PASSWORD=mysecret
java -jar auth-service\target\auth-service-0.0.1-SNAPSHOT.jar
```

```powershell
# PowerShell
$env:JWT_SECRET = "some-long-random-value-at-least-32-bytes"
```

```bash
# bash / zsh / Git Bash
export JWT_SECRET="some-long-random-value-at-least-32-bytes"
```

Useful variables:

| Variable | Default | Meaning |
|----------|---------|---------|
| `DB_URL` | `jdbc:mysql://localhost:3307/parttime_<service>?...` | That service's schema |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | MySQL login |
| `JWT_SECRET` | dev placeholder | HS256 signing key, **32+ bytes** |
| `JWT_EXPIRATION_MINUTES` | `1440` | Token lifetime (24 h) |
| `INTERNAL_TOKEN` | dev placeholder | Shared header for `/internal/**` |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Allowed browser origins (gateway) |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Registry address |
| `EUREKA_HOSTNAME` | `localhost` | How a service registers (Docker uses the service name) |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | Where to fetch shared config |
| `UPLOAD_DIR` | `uploads` (relative to the working directory, i.e. `backend/`) | Folder where uploaded student certificates are stored |
| `MAX_CERTIFICATE_BYTES` | `5242880` (5 MB) | Largest certificate file accepted |
| `MAX_CERTIFICATES_PER_USER` | `10` | Certificate cap per student account |
| `SEED_DEMO_DATA` | `true` | Create demo accounts / sample jobs |
| `MAIL_ENABLED` | `false` | Actually send poster emails |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | SMTP (Mailpit by default) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `MAIL_FROM` | `no-reply@parttime.local` | From address |
| `MAIL_SMTP_AUTH` / `MAIL_STARTTLS` | `false` | Provider auth / TLS |
| `FRONTEND_URL` | `http://localhost:5173` | Link inside the email |

---

## 8. Database

One MySQL container, three schemas, no shared tables and no cross-schema foreign keys:

| Schema | Table | Owner |
|--------|-------|-------|
| `parttime_auth` | `users`, `student_profiles`, `certificates` | auth-service |
| `parttime_job` | `jobs` | job-service |
| `parttime_application` | `applications`, `application_certificates` | application-service |

Student profile rows and certificate metadata are owned by auth-service. The certificate
**files** are not stored in MySQL: auth-service writes them to `UPLOAD_DIR/certificates/`
with random UUID names (only PDF, PNG, JPG/JPEG, WEBP, DOC and DOCX are accepted, 5 MB max,
10 per student by default). The folder is created automatically on the first upload and is
git-ignored (`backend/uploads/`). When running through Docker Compose it is the `auth_uploads`
volume; it is **not** the `mysql_data` volume, so `docker compose down -v` deletes it too.
Back it up (or keep `UPLOAD_DIR` on persistent storage) if you care about uploaded files.

When a student applies, application-service snapshots their profile fields and certificate
metadata into the application row/`application_certificates` (a Feign call to auth-service;
if auth-service is unavailable the application still succeeds without the snapshot). Later
profile edits do not rewrite applications that were already sent. Certificate downloads for
the owning poster/admin/applicant are streamed through application-service, which checks
access and proxies the file from auth-service.

Tables are created/updated by Hibernate (`spring.jpa.hibernate.ddl-auto=update`) the first time
each service starts — there are no SQL migration files. `createDatabaseIfNotExist=true` in the
JDBC URL creates the schema itself.

Inspect them:

```bat
docker compose exec mysql mysql -uroot -proot -e "SHOW DATABASES;"
docker compose exec mysql mysql -uroot -proot -e "SELECT id,name,email,role,enabled FROM parttime_auth.users;"
docker compose exec mysql mysql -uroot -proot -e "SELECT id,title,poster_id,poster_email FROM parttime_job.jobs;"
docker compose exec mysql mysql -uroot -proot -e "SELECT id,job_id,applicant_name,status FROM parttime_application.applications;"
docker compose exec mysql mysql -uroot -proot -e "SELECT id,user_id,title,original_filename,size_bytes FROM parttime_auth.certificates;"
docker compose exec mysql mysql -uroot -proot -e "SELECT id,application_id,title,original_filename FROM parttime_application.application_certificates;"
```

Reset data:

```bat
:: drop one schema, then restart that service — tables and demo data come back
docker compose exec mysql mysql -uroot -proot -e "DROP DATABASE parttime_job;"
```

```bat
:: wipe everything, including the MySQL volume (asks nothing, cannot be undone)
docker compose down -v
```

> `docker compose stop` keeps data. `docker compose down` keeps the volume. Only `down -v`
> deletes it.

---

## 9. Building and rebuilding

```bash
cd backend

mvn -DskipTests package            # all modules
mvn -pl job-service -am -DskipTests package   # one module + what it depends on
mvn clean                          # delete target/ folders
```

**Stop the running services before rebuilding on Windows.** Windows keeps each `-SNAPSHOT.jar`
open while `java -jar` uses it, so Maven cannot rename it and the build fails with:

```
Unable to rename '...\discovery-server-0.0.1-SNAPSHOT.jar'
to '...\discovery-server-0.0.1-SNAPSHOT.jar.original' -> Permission denied
```

That error means exactly one thing: **a service is still running**. Close the console windows
(or stop the Docker stack) and build again.

There are no unit/integration tests in the repository yet; `mvn test` compiles the code and runs
nothing.

---

## 10. Email

`application-service` notifies the poster when someone applies. It sends **after the database
transaction commits** and on a background thread, so a slow or broken SMTP server never blocks
the apply request.

- Default: **Mailpit** on `localhost:1025`, inbox at <http://localhost:8025>. `start-dev.bat`
  sets `MAIL_ENABLED=true` for you.
- With `MAIL_ENABLED=false`, nothing is sent and the log shows a `[mail disabled]` line.
- Real SMTP (Gmail example — use an **app password**, not your normal password):

```bat
set MAIL_ENABLED=true
set MAIL_HOST=smtp.gmail.com
set MAIL_PORT=587
set MAIL_USERNAME=you@gmail.com
set MAIL_PASSWORD=your-app-password
set MAIL_FROM=you@gmail.com
set MAIL_SMTP_AUTH=true
set MAIL_STARTTLS=true
java -jar application-service\target\application-service-0.0.1-SNAPSHOT.jar
```

The email's **To** is the poster, **Reply-To** is the applicant, and the body says the applicant
is *willing to work* with a link to `/jobs/{id}/applicants`.

---

## 11. Docker: run the whole backend in containers

```bash
cd backend
mvn -DskipTests package     # the Dockerfile copies the jars, so build first
cd ..
docker compose --profile stack up -d --build
```

Only `8080` (gateway), `8761` (Eureka), `8888` (config) and `8025` (Mailpit) are published. The
services register in Eureka under their container names (`EUREKA_HOSTNAME=<service-name>`), which
is why `lb://` works inside the Compose network.

A plain `docker compose up -d` (without the profile) still starts only MySQL + Mailpit, which is
what local development needs.

---

## 12. Security notes (read before letting anyone else use it)

- Change `JWT_SECRET` and `INTERNAL_TOKEN`. The values in the repo are development placeholders.
- `/internal/**` must never be reachable from the internet. The gateway does not route it, and
  the services also require the `X-Internal-Token` header.
- Disabling a user takes effect **immediately in auth-service**, but `job-service` and
  `application-service` cannot see the users table, so an already-issued JWT keeps working there
  until it expires. Keep `JWT_EXPIRATION_MINUTES` short if that matters.
- Keep MySQL (`3307`), the services (`8081–8083`), Eureka and Config Server off the public
  internet; publish only the gateway behind HTTPS.
- There is no rate limiting on login/registration yet.

---

## 13. Troubleshooting

| Symptom | Cause and fix |
|---------|---------------|
| `Port 8080 is already in use` (or 8081–8083, 8761, 8888) | An older run is still alive. Close the console windows, or find it: `netstat -ano \| findstr :8080` then `taskkill /PID <pid> /F`. |
| `503 Service Unavailable` from the gateway | A service is not registered yet. Wait a few seconds and reload <http://localhost:8761>. |
| `502` with "downstream service could not complete" | A Feign call between services failed — usually `job-service` is down. Check its window/log. |
| A service exits right after start | Port in use, or MySQL not ready. Read the last lines of its window. |
| `Communications link failure` / `Unknown database` | MySQL is not up yet. `docker compose ps` should show `(healthy)`. `createDatabaseIfNotExist=true` creates the schema on first start. |
| `Error response from daemon: ... pipe` | Docker Desktop is not running. Start it and wait for "Engine running". |
| Empty job list | Look for `Seeded 12 demo jobs` in the job-service window; check `SEED_DEMO_DATA` is not `false`. |
| Admin stats show 0 jobs / 0 applications | The dashboard degrades to 0 when Feign cannot reach the other services. Check they are registered in Eureka. |
| Poster gets no email | `MAIL_ENABLED` must be `true` for **application-service**, and Mailpit must be running. |
| UI says `403 You do not have permission to do that` | Check the JSON body: `"code":"FORBIDDEN"` is a real role problem (e.g. a `POSTER` calling apply); `"code":"CSRF"` means a stale security token, which the SPA retries automatically. |
| Service log: `CSRF token rejected for POST ...` | The browser sent an `X-XSRF-TOKEN` header that did not match its `XSRF-TOKEN` cookie. Usually a cached page: hard-reload the browser. The client also clears and retries once by itself. |
| `Unable to rename ... .jar.original -> Permission denied` on build | Services are still running and holding the jars. Stop them, then build. |
| `java -version` shows 17 or 8 | Install JDK 21 and point `JAVA_HOME` at it; reopen the terminal. |
| Build works, but `start-dev.bat` opens windows that close instantly | Run `mvn -DskipTests package` manually in `backend/` and read the error. |
| Everything is slow the first time | Maven downloads dependencies and Spring Boot compiles 7 modules; later runs take seconds. |

---

## 14. Related docs

- `../README.md` — architecture, API table, design decisions.
- `../frontend/README.md` — the website, routes, and how login/CSRF work in the browser.
