export const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
export const MOVIE_ID = __ENV.MOVIE_ID;

export function requireMovieId() {
  if (!MOVIE_ID) {
    throw new Error("MOVIE_ID environment variable is required for this test.");
  }
}

export function segmentName(index) {
  return `segment_${String(index).padStart(3, "0")}.ts`;
}
