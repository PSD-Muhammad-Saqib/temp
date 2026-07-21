const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
const AUTH_STORAGE_KEY = "streaming-platform-auth";

export type AuthCredentials = {
  username: string;
  password: string;
};

export type AuthUser = {
  username: string;
  roles: string[];
};

export function toBasicAuth(credentials: AuthCredentials) {
  return `Basic ${window.btoa(`${credentials.username}:${credentials.password}`)}`;
}

export async function verifyLogin(credentials: AuthCredentials): Promise<AuthUser> {
  let response: Response;

  try {
    response = await fetch(`${API_BASE_URL}/api/v1/auth/login`, {
      method: "GET",
      headers: {
        Authorization: toBasicAuth(credentials),
      },
    });
  } catch {
    throw new Error("Backend is not reachable. Check that the API is running and CORS is allowed.");
  }

  if (!response.ok) {
    throw new Error(response.status === 401 ? "Invalid username or password." : "Unable to verify login.");
  }

  return response.json() as Promise<AuthUser>;
}

export function persistAuthSession(user: AuthUser, credentials: AuthCredentials) {
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify({ user, credentials }));
}

export function readAuthSession(): { user: AuthUser; credentials: AuthCredentials } | null {
  const raw = localStorage.getItem(AUTH_STORAGE_KEY);
  if (!raw) {
    return null;
  }

  try {
    return JSON.parse(raw) as { user: AuthUser; credentials: AuthCredentials };
  } catch {
    localStorage.removeItem(AUTH_STORAGE_KEY);
    return null;
  }
}

export function clearAuthSession() {
  localStorage.removeItem(AUTH_STORAGE_KEY);
}
