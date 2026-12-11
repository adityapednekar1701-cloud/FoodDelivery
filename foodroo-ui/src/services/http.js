import { API_BASE } from "../config.js";

const KEY = "token";
export const tokenStore = {
  get: () => localStorage.getItem(KEY),
  set: (t) => localStorage.setItem(KEY, t),
  clear: () => localStorage.removeItem(KEY),
};

export class ApiError extends Error {
  constructor(status, message, url) {
    super(message);
    this.status = status;
    this.url = url;
  }
}

const FALLBACK = {
  401: "Your session has expired. Please log in again.",
  403: "You don't have permission to do that.",
  404: "Not found.",
  503: "A service is temporarily unavailable. Please try again in a moment.",
};

export const qs = (params = {}) => {
  const q = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== "") q.set(k, v);
  });
  const s = q.toString();
  return s ? `?${s}` : "";
};

/** Single place every request goes through. Logs to the console for easy debugging. */
export async function http(path, { method = "GET", body, headers = {}, auth = true } = {}) {
  const url = `${API_BASE}${path}`;
  const token = tokenStore.get();

  let res;
  try {
    res = await fetch(url, {
      method,
      headers: {
        ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
        ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch (e) {
    console.error(`[API] ${method} ${url} -> network/CORS error`, e);
    throw new ApiError(0, `Cannot reach the API gateway at ${API_BASE || "this origin"}. Is it running, and is CORS enabled?`, url);
  }

  const text = await res.text();
  let data = null;
  if (text) {
    try { data = JSON.parse(text); } catch { data = text; }
  }
  console.debug(`[API] ${method} ${url} -> ${res.status}`, data);

  if (!res.ok) {
    if (res.status === 401 && auth && token) {
      tokenStore.clear();
      window.dispatchEvent(new Event("auth:logout"));
    }
    throw new ApiError(res.status, data?.message || FALLBACK[res.status] || `Request failed (${res.status})`, url);
  }
  return data;
}
