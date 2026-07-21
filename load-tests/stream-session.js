import http from "k6/http";
import { check, sleep } from "k6";
import { BASE_URL, MOVIE_ID, requireMovieId } from "./shared.js";

requireMovieId();

export const options = {
  vus: 100,
  duration: "2m",
  thresholds: {
    http_req_failed: ["rate<0.02"],
    http_req_duration: ["p(95)<2000"],
  },
};

export default function () {
  const response = http.get(`${BASE_URL}/api/v1/movies/${MOVIE_ID}/stream`);

  check(response, {
    "stream session returns 200": (r) => r.status === 200,
  });

  sleep(1);
}
