const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export type BackendStatus = "checking" | "online" | "offline";

export async function checkBackendStatus(signal?: AbortSignal): Promise<BackendStatus> {
  try {
    const response = await fetch(`${API_BASE_URL}/actuator/health`, {
      method: "GET",
      signal,
    });

    return response.ok ? "online" : "offline";
  } catch {
    return "offline";
  }
}
