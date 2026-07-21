export type AppPage = "discover" | "movies" | "uploads" | "encoding" | "streaming";

export const APP_PAGES: Array<{ id: AppPage; label: string }> = [
  { id: "discover", label: "Discover" },
  { id: "movies", label: "Movies" },
  { id: "uploads", label: "Uploads" },
  { id: "encoding", label: "Encoding" },
  { id: "streaming", label: "Streaming" },
];
