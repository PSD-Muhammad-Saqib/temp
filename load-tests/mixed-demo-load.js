import http from "k6/http";
import { check, sleep } from "k6";
import { BASE_URL, MOVIE_ID, requireMovieId, segmentName } from "./shared.js";

requireMovieId();

export const options = {
  scenarios: {
    browse_users: {
      executor: "constant-vus",
      vus: 25,
      duration: "5m",
      exec: "browseMovies",
    },
    session_users: {
      executor: "constant-vus",
      vus: 25,
      duration: "5m",
      exec: "createStreamSessions",
    },
    playback_users: {
      executor: "ramping-vus",
      startVUs: 10,
      stages: [
        { duration: "1m", target: 20 },
        { duration: "1m", target: 35 },
        { duration: "1m", target: 50 },
        { duration: "2m", target: 50 },
      ],
      exec: "playbackFlow",
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.03"],
    http_req_duration: ["p(95)<2500"],
  },
};

export function browseMovies() {
  const response = http.get(`${BASE_URL}/api/v1/movies`);
  check(response, {
    "browse returns 200": (r) => r.status === 200,
  });
  sleep(1);
}

export function createStreamSessions() {
  const response = http.get(`${BASE_URL}/api/v1/movies/${MOVIE_ID}/stream`);
  check(response, {
    "stream session returns 200": (r) => r.status === 200,
  });
  sleep(1);
}

export function playbackFlow() {
  const master = http.get(`${BASE_URL}/api/v1/streams/${MOVIE_ID}/master.m3u8`);
  check(master, {
    "mixed master returns 200": (r) => r.status === 200,
  });

  const variant = http.get(`${BASE_URL}/api/v1/streams/${MOVIE_ID}/variants/720p.m3u8`);
  check(variant, {
    "mixed variant returns 200": (r) => r.status === 200,
  });

  for (let index = 0; index < 3; index += 1) {
    const segment = http.get(
      `${BASE_URL}/api/v1/streams/${MOVIE_ID}/variants/720p/segments/${segmentName(index)}`,
    );
    check(segment, {
      [`mixed segment ${index} returns 200`]: (r) => r.status === 200,
    });
    sleep(2);
  }
}
