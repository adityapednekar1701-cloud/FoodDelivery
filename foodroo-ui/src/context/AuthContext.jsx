import { createContext, useContext, useEffect, useMemo, useState, useCallback } from "react";
import { authService } from "../services/authService.js";
import { tokenStore } from "../services/http.js";

const AuthContext = createContext(null);
export const useAuth = () => useContext(AuthContext);

function decode(token) {
  try {
    const p = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    return JSON.parse(atob(p));
  } catch { return null; }
}

function validToken() {
  const t = tokenStore.get();
  if (!t) return null;
  const exp = decode(t)?.exp;
  if (!exp || exp * 1000 <= Date.now()) { tokenStore.clear(); return null; }
  return t;
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(validToken);

  const logout = useCallback(() => { tokenStore.clear(); setToken(null); }, []);
  useEffect(() => {
    window.addEventListener("auth:logout", logout);
    return () => window.removeEventListener("auth:logout", logout);
  }, [logout]);

  const login = useCallback(async (email, password) => {
    const { token: t } = await authService.login(email, password);
    tokenStore.set(t);
    setToken(t);
  }, []);

  const register = useCallback(async (form) => {
    await authService.register(form);
    await login(form.userEmail, form.userPassword);
  }, [login]);

  const value = useMemo(() => {
    const claims = token ? decode(token) : null;
    return { isAuthed: !!token, role: claims?.role ?? null, isAdmin: claims?.role === "ADMIN", login, register, logout };
  }, [token, login, register, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
