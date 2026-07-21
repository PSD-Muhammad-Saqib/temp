import type { AuthCredentials } from "./auth";
import { toBasicAuth } from "./auth";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export type CreateMoviePayload = {
  title: string;
  genre: string;
  description: string;
};

export type MovieRecord = {
  id: string;
  title: string;
  genre: string;
  description: string;
  status: string;
  rawVideoKey: string | null;
  hlsMasterPlaylistKey: string | null;
  failureReason: string | null;
  createdAt: string;
  updatedAt: string;
};

export type VideoUploadResult = {
  movieId: string;
  rawVideoKey: string;
  status: string;
};

export type StreamingSession = {
  movieId: string;
  playbackUrl: string;
  expiresAt: string;
  cacheHit: boolean;
};

export type MovieLifecycleEvent = {
  lifecycle: string;
  movie: MovieRecord;
};

export type MovieRenditionReadyEvent = {
  movieId: string;
  rendition: string;
  status: string;
};

export type MovieLifecycleConnectionState = "connecting" | "connected" | "disconnected";
export type MovieSearchFilters = {
  title?: string;
  genre?: string;
  status?: string;
};

export async function listMovies(filters?: MovieSearchFilters): Promise<MovieRecord[]> {
  const query = new URLSearchParams();

  if (filters?.title?.trim()) {
    query.set("title", filters.title.trim());
  }

  if (filters?.genre?.trim()) {
    query.set("genre", filters.genre.trim());
  }

  if (filters?.status?.trim()) {
    query.set("status", filters.status.trim());
  }

  const url = query.size > 0
    ? `${API_BASE_URL}/api/v1/movies?${query.toString()}`
    : `${API_BASE_URL}/api/v1/movies`;

  const response = await fetch(url, {
    method: "GET",
  });

  if (!response.ok) {
    throw new Error("Unable to load movies.");
  }

  return response.json() as Promise<MovieRecord[]>;
}

export async function createMovie(credentials: AuthCredentials, payload: CreateMoviePayload): Promise<MovieRecord> {
  const response = await fetch(`${API_BASE_URL}/api/v1/movies`, {
    method: "POST",
    headers: {
      Authorization: toBasicAuth(credentials),
      "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    throw new Error("Unable to create movie record.");
  }

  return response.json() as Promise<MovieRecord>;
}

export async function uploadMovieVideo(
  credentials: AuthCredentials,
  movieId: string,
  file: File,
): Promise<VideoUploadResult> {
  const formData = new FormData();
  formData.append("file", file);

  const response = await fetch(`${API_BASE_URL}/api/v1/movies/${movieId}/video`, {
    method: "POST",
    headers: {
      Authorization: toBasicAuth(credentials),
    },
    body: formData,
  });

  if (!response.ok) {
    throw new Error("Movie created, but video upload failed.");
  }

  return response.json() as Promise<VideoUploadResult>;
}

export async function createStreamingSession(movieId: string): Promise<StreamingSession> {
  const response = await fetch(`${API_BASE_URL}/api/v1/movies/${movieId}/stream`, {
    method: "GET",
  });

  if (!response.ok) {
    throw new Error(response.status === 409 ? "This movie is not ready for playback yet." : "Unable to start playback.");
  }

  return response.json() as Promise<StreamingSession>;
}

export async function deleteMovie(credentials: AuthCredentials, movieId: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}/api/v1/movies/${movieId}`, {
    method: "DELETE",
    headers: {
      Authorization: toBasicAuth(credentials),
    },
  });

  if (!response.ok) {
    throw new Error("Unable to delete movie.");
  }
}

export function subscribeToMovieLifecycle(
  onEvent: (event: MovieLifecycleEvent) => void,
  onRenditionReady?: (event: MovieRenditionReadyEvent) => void,
  onConnectionStateChange?: (state: MovieLifecycleConnectionState) => void,
): () => void {
  onConnectionStateChange?.("connecting");

  const eventSource = new EventSource(`${API_BASE_URL}/api/v1/movies/events`);

  eventSource.addEventListener("connected", () => {
    onConnectionStateChange?.("connected");
  });

  eventSource.addEventListener("movie-lifecycle", (event) => {
    try {
      const payload = JSON.parse((event as MessageEvent<string>).data) as MovieLifecycleEvent;
      onEvent(payload);
    } catch {
      onConnectionStateChange?.("disconnected");
    }
  });

  eventSource.addEventListener("movie-rendition-ready", (event) => {
    try {
      const payload = JSON.parse((event as MessageEvent<string>).data) as MovieRenditionReadyEvent;
      onRenditionReady?.(payload);
    } catch {
      onConnectionStateChange?.("disconnected");
    }
  });

  eventSource.onerror = () => {
    onConnectionStateChange?.("disconnected");
  };

  return () => {
    eventSource.close();
    onConnectionStateChange?.("disconnected");
  };
}
