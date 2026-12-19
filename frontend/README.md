# Frontend — the website (React + Vite)

This folder is the part users see in a browser: job search, job details, login, the poster
dashboard and the admin dashboard.

It contains **only the screens**. Every piece of data (jobs, users, applications) comes from
the backend on port **8080**. If the backend is not running, the pages still load but lists are
empty and login fails.

```
Browser  ──/api/*──►  Vite dev server :5173  ──proxy──►  api-gateway :8080  ──►  services
```

---

## 1. What you need on your machine

| Tool | Version | Check it |
|------|---------|----------|
| Node.js | 18 or newer (20 LTS is best) | `node -v` |
| npm | comes with Node.js | `npm -v` |

Not installed? Get the LTS installer from <https://nodejs.org>, then open a **new** terminal
so the PATH is picked up.

You also need the **backend** running. The recommended way is the `start-dev.bat` file in the
project root — it starts the backend *and* this frontend for you. If you only want the frontend,
start the backend first with `run-backend.bat` (all backend services in one window; needs Python 3)
or see `../backend/README.md` for the other ways.

---

## 2. Quick start

```bat
cd /d "C:\Users\DELL\Desktop\My Files\ML\parttime-jobs\frontend"
npm install
npm run dev
```

What each line does:

1. `cd` — go into this folder. `npm` commands must run **here**, not in the project root.
2. `npm install` — downloads React, Vite and friends into `node_modules/`. First run takes
   1–3 minutes; later runs are instant. Run it again after changing `package.json`.
3. `npm run dev` — starts the dev server with hot reload.

You should see something like:

```
  VITE v5.4.x  ready in 412 ms

  ➜  Local:   http://localhost:5173/
  ➜  press h + enter to show help
```

Open **http://localhost:5173**. Press `Ctrl+C` in that terminal to stop it.

### What you should see

- A job list (12 sample jobs on a fresh database) with search, city filter and category chips.
- `/login` and `/register` working with the demo accounts.
- Applying to a job, then `Mailpit` at <http://localhost:8025> showing the poster email.

If the list is empty and the browser console shows `Failed to fetch`, the backend is not up.
Check <http://localhost:8080/api/health> — it should return JSON with `"status":"ok"`.

---

## 3. How the frontend reaches the backend

All calls use relative paths: `fetch('/api/jobs')`, never `http://localhost:8080/...`.

In development, `vite.config.js` forwards anything starting with `/api` to
`http://localhost:8080`:

```js
server: {
  port: 5173,
  proxy: { '/api': { target: 'http://localhost:8080', changeOrigin: true } },
}
```

That proxy is why you do **not** see CORS errors while developing — the browser thinks it is
talking to the same server. The `preview` section mirrors the same proxy on port 4173.

To point the app at a different API (for example a deployed backend), set `VITE_API_URL`
**before** building or starting:

```bat
set VITE_API_URL=https://api.yourdomain.com/api
npm run build
```

`src/api.js` reads it as `import.meta.env.VITE_API_URL || '/api'`.

---

## 4. Scripts

| Command | What it does |
|---------|--------------|
| `npm run dev` | Dev server on **5173**, hot reload, `/api` proxied to 8080 |
| `npm run build` | Production build into `dist/` (minified HTML/CSS/JS) |
| `npm run preview` | Serves the built `dist/` on **4173** (also proxies `/api`) |
| `npm install` | Installs dependencies from `package.json` |

There is no test runner configured in this project.

---

## 5. Where things live

```
frontend/
├── index.html              # page shell (title, favicon, #root)
├── vite.config.js          # dev port + /api proxy
├── package.json            # dependencies and scripts
└── src/
    ├── main.jsx            # React entry point
    ├── App.jsx             # all routes
    ├── api.js              # every backend call in one place (JWT + CSRF)
    ├── styles.css          # all styling
    ├── utils.js            # small helpers (dates, pay formatting, file sizes/downloads)
    ├── auth/
    │   ├── AuthContext.jsx     # keeps the logged-in user in memory
    │   └── ProtectedRoute.jsx  # redirects if role is not allowed
    ├── components/
    │   ├── Layout.jsx          # header, nav, footer
    │   ├── JobCard.jsx         # one job in the list
    │   └── ApplicantDetails.jsx # applicant profile snapshot + certificate downloads
    └── pages/
        ├── Home.jsx            # job list + search/filters
        ├── JobDetail.jsx       # single job + apply form (prefills phone, links to profile)
        ├── Login.jsx
        ├── Register.jsx
        ├── Profile.jsx         # student details + certificate upload/delete/download
        ├── MyApplications.jsx  # student's applications
        ├── PostJob.jsx         # create a listing
        ├── PosterDashboard.jsx # my listings + "Applicants" section across all jobs
        ├── JobApplicants.jsx   # applicants per job + expandable details + status buttons
        └── AdminDashboard.jsx  # stats + enable/disable users
```

### Routes and who can open them

| URL | Page | Who |
|-----|------|-----|
| `/` | Home (job list) | everyone |
| `/jobs/:id` | Job detail | everyone |
| `/login`, `/register` | Auth | everyone |
| `/profile` | My profile (details + certificates) | `USER` |
| `/applications` | My applications | `USER` |
| `/post` | Create a job | `POSTER`, `ADMIN` |
| `/poster` | My listings | `POSTER`, `ADMIN` |
| `/jobs/:id/applicants` | Applicants for one job | owner `POSTER`, `ADMIN` |
| `/admin` | Admin dashboard | `ADMIN` |

`ProtectedRoute` only hides screens; the backend enforces the same rules. Never rely on the
frontend for security.

### Student profile and recruiter applicant details

- Signed-in students (`USER`) get a **My profile** link in the header. `/profile` edits phone,
  city, education, skills (comma-separated), experience, availability and a short "about".
- The same page uploads certificates (title required; issuer/date optional) as PDF, PNG,
  JPG/JPEG, WEBP, DOC or DOCX, up to 5 MB each and 10 per student. The upload is sent as
  `multipart/form-data` through `api.uploadCertificate(formData)`; downloads are authenticated
  `GET` requests saved as Blobs (`api.downloadProfileCertificate`).
- On the job detail page the apply form prefills the phone from the profile and tells the
  student what the employer will see. When they apply, the backend snapshots their profile
  and certificate list into the application.
- Recruiters see a **"View details"** button on each applicant in `/poster` (the "Applicants"
  section lists applications across all their jobs) and `/jobs/:id/applicants`. Expanding it
  shows the snapshot (city, education, skills, availability, experience, about and
  certificates with download buttons) using the shared `ApplicantDetails` component.
- If an application was sent before the student filled in a profile, the details panel says
  so; older applications keep working because the new snapshot fields are optional.

---

## 6. Login, token and CSRF in plain words

1. `POST /api/auth/login` returns a JWT. It is stored in `localStorage` under `pt_token`.
2. Every request adds `Authorization: Bearer <token>`.
3. Requests that change data (`POST`, `PATCH`, `DELETE`) also need a CSRF token:
   `GET /api/auth/csrf` sets an `XSRF-TOKEN` cookie, and the client sends the same value in the
   `X-XSRF-TOKEN` header.
4. If a request comes back `403` (token expired or cookie stale), the client clears its cached
   CSRF value and the cookie, fetches a fresh pair and retries **once** — that is the retry logic
   in `api.js`. The token sent always comes from the cookie at send time, so the two cannot drift.
5. Logging out deletes the token and the cached CSRF value.

A `403` body carries a `code` that tells the two cases apart:

- `"code":"CSRF"` — the security token was stale; retry after a reload.
- `"code":"FORBIDDEN"` — the account's role really is not allowed (e.g. a poster trying to apply).
  The body also includes `"role"`, so the UI can name the account type.

All tabs of the app share one `pt_token` in `localStorage`. Logging in as a different account in
another tab replaces it for every tab, so a page can look like "Aarav (student)" while its
requests carry the poster's token. `AuthContext` re-reads `/auth/me` on window focus, on a
`storage` change, and after a `403`, so the header and the forms always match the real account.

Because the JWT lives in `localStorage`, any script injected into the page could read it. That is
an acceptable trade-off for a student project; a production app would prefer an `httpOnly`
cookie plus a refresh-token flow.

---

## 7. Building for production

```bat
cd /d "C:\Users\DELL\Desktop\My Files\ML\parttime-jobs\frontend"
npm run build
```

The result is a static site in `dist/` — no Node.js needed on the server.

Two deployment shapes:

**A. Same domain as the API (simplest).** Serve `dist/` with Nginx or Caddy and reverse-proxy
`/api` to the gateway. No `VITE_API_URL` needed, no CORS needed.

**B. Static host (Render Static Site, Netlify, Vercel, S3, GitHub Pages).** Set the API URL at
build time:

```bat
set VITE_API_URL=https://api.yourdomain.com/api
npm run build
```

Then allow that origin on the backend (`CORS_ORIGINS` on the gateway), or every call fails with
a CORS error. If the static site and the API are on different sites (for example Render
Static Site + Render Web Service, `https://app.onrender.com` and
`https://api.onrender.com`), the backend must also set `CSRF_COOKIE_SAME_SITE=None` and
`CSRF_COOKIE_SECURE=true` so the browser sends the `XSRF-TOKEN` cookie on credentialed calls.
The repo's `render.yaml` already sets these for the Render backend services.

**Render Static Site settings used by this project**

| Setting | Value |
|---------|-------|
| Repository / branch | `Part-Time-Job-Finder`, branch you deploy (e.g. `first-deployment` or `main`) |
| Root Directory | `frontend` |
| Build Command | `npm ci && npm run build` |
| Publish Directory | `dist` |
| Environment variable | `VITE_API_URL=https://<your-api-gateway>.onrender.com/api` |
| Rewrite rule | `/*` → `/index.html` (so routes like `/jobs/5` and `/profile` survive a refresh) |

After changing `VITE_API_URL` in Render, trigger **Manual Deploy → Clear build cache & deploy**
so Vite rebuilds the bundle with the new value. The backend deployment steps (Blueprint,
database, CORS, persistent certificate disk) are in `../backend/README.md` section 12.

In both cases, configure an **SPA rewrite**: any unknown path must return `index.html`.
Otherwise refreshing `/jobs/5` returns 404 because that file does not exist on disk.

---

## 8. Troubleshooting

| Symptom | Cause and fix |
|---------|---------------|
| `'vite' is not recognized as an internal or external command` | `node_modules` is missing or broken. Run `rmdir /s /q node_modules` then `npm install`. |
| Blank page, console shows `Failed to fetch` | Backend is down. Open <http://localhost:8080/api/health>; start the stack with `start-dev.bat`. |
| Job list empty but API works | Services started but `job-service` has no data yet, or `SEED_DEMO_DATA=false`. See the backend README. |
| Logged in but every call returns `401` | Stale token. Log out and in, or delete `pt_token` in DevTools → Application → Local Storage. |
| `403` with "Your security token expired" | The CSRF cookie and header disagreed (stale page or stale cookie). The client fixes it automatically; if it persists, hard-reload with `Ctrl+F5`. |
| `403` with "You do not have permission to do that" | A real role problem, e.g. an employer trying to apply. Check which account is signed in. |
| Header says "student" but actions fail as if it were an employer | Another tab replaced the shared `pt_token`. The app re-syncs on tab focus and after the 403; click the window (or reload) and the header will match. |
| `Port 5173 is already in use` | Another dev server is running. Stop it, or `npm run dev -- --port 5174`. |
| `npm install` fails behind a company proxy | `npm config set proxy http://host:port` and `npm config set https-proxy http://host:port`, then retry. |
| Works in dev, CORS error in production | Dev uses the Vite proxy; production does not. Set `CORS_ORIGINS` on the gateway to the real origin (exact scheme/host, no trailing slash). |
| `403` CSRF / cookie not sent after deploying frontend and API separately | Backend needs `CSRF_COOKIE_SAME_SITE=None` and `CSRF_COOKIE_SECURE=true` on auth/job/application (already set by `render.yaml`), and the frontend must be on HTTPS. Set `CORS_ORIGINS` to the exact frontend origin. Cross-site cookies may be blocked by strict browser tracking protection; use a same-site custom domain/proxy if needed. |
| API calls go to the wrong URL on Render | `VITE_API_URL` is read at build time; set it in Render Environment, then redeploy with build cache cleared. |
| Refreshing a page gives 404 in production | Missing SPA rewrite to `index.html` on the web server. |
| Styles look stale after `npm run build` | Hard refresh (`Ctrl+F5`); the browser cached the old asset names. |

---

## 9. Related docs

- `../README.md` — the whole system, architecture, API reference.
- `../backend/README.md` — how to start the services, database, email, ports.
