import http from "k6/http";
import { check, sleep } from "k6";
import { BASE_URL } from "./shared.js";

export const options = {
  vus: 100,
  duration: "2m",
  thresholds: {
    http_req_failed: ["rate<0.02"],
    http_req_duration: ["p(95)<1500"],
  },
};

export default function () {
  const response = http.get(`${BASE_URL}/api/v1/movies`);

  check(response, {
    "movies list returns 200": (r) => r.status === 200,
  });

  sleep(1);
}
