const API_BASE = import.meta.env.VITE_API_URL || '/api';
const TOKEN_KEY = 'pt_token';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

function notifyAuth(event) {
  if (typeof window !== 'undefined') window.dispatchEvent(new Event(event));
}

let csrfToken = null;

function readCookie(name) {
  return document.cookie.split('; ').reduce((acc, part) => {
    const [key, ...rest] = part.split('=');
    return key === name ? decodeURIComponent(rest.join('=')) : acc;
  }, '');
}

function clearCsrfCookie() {
  // Only removes the cookie this app sets (path "/"); harmless if absent.
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/';
}

async function fetchCsrf(force = false) {
  const fromCookie = readCookie('XSRF-TOKEN');
  if (!force && fromCookie) return fromCookie;
  if (!force && csrfToken) return csrfToken;
  try {
    // no-store: a cached copy of this JSON would hold an old token while the
    // browser has a newer cookie, and every POST would then fail with a 403.
    const res = await fetch(`${API_BASE}/auth/csrf`, {
      credentials: 'include',
      cache: 'no-store',
    });
    const data = await res.json().catch(() => null);
    // The cookie is what the server compares against, so prefer it.
    csrfToken = readCookie('XSRF-TOKEN') || data?.token || null;
  } catch {
    csrfToken = readCookie('XSRF-TOKEN') || null;
  }
  return csrfToken;
}

/**
 * The backend uses a double-submit cookie: it compares the X-XSRF-TOKEN header
 * with the XSRF-TOKEN cookie. Read the cookie at send time so the two can never
 * drift apart (a cached in-memory token once caused a permanent 403).
 */
async function csrfForRequest() {
  return readCookie('XSRF-TOKEN') || fetchCsrf();
}

async function request(path, { method = 'GET', body, retry = true } = {}) {
  const headers = {};
  const isForm = typeof FormData !== 'undefined' && body instanceof FormData;
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';

  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;

  const unsafe = !['GET', 'HEAD', 'OPTIONS'].includes(method);
  if (unsafe) {
    const csrf = await csrfForRequest();
    if (csrf) headers['X-XSRF-TOKEN'] = csrf;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    credentials: 'include',
    body: body !== undefined ? (isForm ? body : JSON.stringify(body)) : undefined,
  });

  const text = await res.text();
  let data;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  // A stale CSRF pair is retryable (the server flags it with code "CSRF").
  // A real permission failure is not — retrying it would just repeat the work.
  if (res.status === 403 && unsafe && retry) {
    const csrfFailure = data?.code === 'CSRF' || data?.code === undefined;
    if (csrfFailure) {
      csrfToken = null;
      clearCsrfCookie();
      await fetchCsrf(true);
      return request(path, { method, body, retry: false });
    }
  }

  if (!res.ok) {
    const error = new Error(data?.message || `Request failed (${res.status})`);
    error.status = res.status;
    error.code = data?.code;
    error.role = data?.role;
    error.fieldErrors = data?.fieldErrors || {};

    // Keep the UI honest about which account is actually signed in: the token
    // is shared by every tab, so another tab's login can replace it silently.
    if (res.status === 401) {
      notifyAuth('pt:unauthorized');
    } else if (res.status === 403 && data?.code === 'FORBIDDEN') {
      notifyAuth('pt:forbidden');
    }

    throw error;
  }

  return data;
}

function filenameFromDisposition(disposition) {
  const extended = /filename\*=UTF-8''([^;]+)/i.exec(disposition);
  if (extended) {
    try {
      return decodeURIComponent(extended[1].trim());
    } catch {
      return extended[1].trim();
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(disposition);
  return plain ? plain[1].trim() : '';
}

/** GET a binary/download response (certificates) with the same JWT as request(). */
async function requestBlob(path) {
  const headers = {};
  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;

  const res = await fetch(`${API_BASE}${path}`, {
    method: 'GET',
    headers,
    credentials: 'include',
    cache: 'no-store',
  });

  if (!res.ok) {
    let data = null;
    try {
      data = await res.json();
    } catch {
      // not JSON (e.g. 404 HTML from a proxy)
    }
    const error = new Error(data?.message || `Request failed (${res.status})`);
    error.status = res.status;
    error.code = data?.code;
    if (res.status === 401) notifyAuth('pt:unauthorized');
    throw error;
  }

  const filename = filenameFromDisposition(res.headers.get('Content-Disposition') || '');
  return { blob: await res.blob(), filename };
}

export const api = {
  csrf: () => fetchCsrf(true),

  // auth
  register: (body) => request('/auth/register', { method: 'POST', body }),
  login: (body) => request('/auth/login', { method: 'POST', body }),
  me: () => request('/auth/me'),
  logout: () => {
    setToken(null);
    csrfToken = null;
  },

  // catalogue
  jobs: ({ q, category, city } = {}) => {
    const params = new URLSearchParams();
    if (q) params.set('q', q);
    if (category) params.set('category', category);
    if (city) params.set('city', city);
    const qs = params.toString();
    return request(`/jobs${qs ? `?${qs}` : ''}`);
  },
  job: (id) => request(`/jobs/${id}`),
  meta: () => request('/meta'),

  // poster
  createJob: (body) => request('/jobs', { method: 'POST', body }),
  myJobs: () => request('/jobs/mine'),
  jobApplications: (id) => request(`/jobs/${id}/applications`),
  updateApplicationStatus: (id, status) =>
    request(`/applications/${id}/status`, { method: 'PATCH', body: { status } }),

  // job seeker
  apply: (id, body) => request(`/jobs/${id}/apply`, { method: 'POST', body }),
  myApplications: () => request('/applications/me'),

  // student profile + certificates
  profile: () => request('/profile'),
  updateProfile: (body) => request('/profile', { method: 'PUT', body }),
  uploadCertificate: (formData) =>
    request('/profile/certificates', { method: 'POST', body: formData }),
  deleteCertificate: (id) =>
    request(`/profile/certificates/${id}`, { method: 'DELETE' }),
  downloadProfileCertificate: (id) =>
    requestBlob(`/profile/certificates/${id}/file`),

  // poster: applications received across all jobs
  receivedApplications: () => request('/applications/received'),
  downloadApplicationCertificate: (applicationId, certificateId) =>
    requestBlob(`/applications/${applicationId}/certificates/${certificateId}`),

  // admin
  adminUsers: () => request('/admin/users'),
  adminStats: () => request('/admin/stats'),
  adminSetEnabled: (id, enabled) =>
    request(`/admin/users/${id}/enabled?enabled=${enabled}`, { method: 'PATCH' }),
};
