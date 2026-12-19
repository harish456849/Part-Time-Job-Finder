import { createContext, useContext, useEffect, useState } from 'react';
import { api, getToken, setToken } from '../api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  /**
   * Re-read the signed-in user from the stored token.
   *
   * Every tab for this origin shares the same `pt_token` in localStorage, so a
   * login (or logout) in one tab silently changes the identity behind the
   * token that another tab is using. Without this the page keeps showing
   * "Aarav (student)" from an earlier render while requests actually carry the
   * poster's token — which then fail with a confusing 403.
   */
  async function refreshUser() {
    if (!getToken()) {
      setUser(null);
      return null;
    }
    try {
      const me = await api.me();
      setUser(me);
      return me;
    } catch {
      setToken(null);
      setUser(null);
      return null;
    }
  }

  useEffect(() => {
    let active = true;
    refreshUser().finally(() => {
      if (active) setLoading(false);
    });

    const onFocus = () => refreshUser();
    const onStorage = (event) => {
      // key === null means another tab cleared storage entirely.
      if (event.key === 'pt_token' || event.key === null) refreshUser();
    };
    // Raised by api.js: 403 from a role check, or 401 from an expired token.
    const onForbidden = () => refreshUser();
    const onUnauthorized = () => {
      setToken(null);
      setUser(null);
    };

    window.addEventListener('focus', onFocus);
    window.addEventListener('storage', onStorage);
    window.addEventListener('pt:forbidden', onForbidden);
    window.addEventListener('pt:unauthorized', onUnauthorized);

    return () => {
      active = false;
      window.removeEventListener('focus', onFocus);
      window.removeEventListener('storage', onStorage);
      window.removeEventListener('pt:forbidden', onForbidden);
      window.removeEventListener('pt:unauthorized', onUnauthorized);
    };
  }, []);

  async function login(email, password) {
    const res = await api.login({ email, password });
    setToken(res.token);
    setUser(res.user);
    return res.user;
  }

  async function register(payload) {
    const res = await api.register(payload);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  }

  function logout() {
    api.logout();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
