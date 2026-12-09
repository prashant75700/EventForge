import axios from 'axios';

const TOKEN_KEY = 'eventforge_token';
const ORG_KEY = 'eventforge_org';

const apiClient = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function getOrganization() {
  const raw = localStorage.getItem(ORG_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function setAuth(token, organization) {
  localStorage.setItem(TOKEN_KEY, token);
  if (organization) {
    localStorage.setItem(ORG_KEY, JSON.stringify(organization));
  }
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ORG_KEY);
}

export function getErrorMessage(err, fallback = 'Something went wrong') {
  return (
    err?.response?.data?.error ||
    err?.response?.data?.message ||
    err?.message ||
    fallback
  );
}

export default apiClient;
