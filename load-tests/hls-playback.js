import http from "k6/http";
import { check, sleep } from "k6";
import { BASE_URL, MOVIE_ID, requireMovieId, segmentName } from "./shared.js";

requireMovieId();

export const options = {
  scenarios: {
    viewers: {
      executor: "ramping-vus",
      startVUs: 10,
      stages: [
        { duration: "1m", target: 25 },
        { duration: "1m", target: 50 },
        { duration: "1m", target: 75 },
        { duration: "1m", target: 100 },
        { duration: "2m", target: 100 },
        { duration: "1m", target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.03"],
    http_req_duration: ["p(95)<2500"],
  },
};

export default function () {
  const master = http.get(`${BASE_URL}/api/v1/streams/${MOVIE_ID}/master.m3u8`);
  check(master, {
    "master playlist returns 200": (r) => r.status === 200,
  });

  const variant = http.get(`${BASE_URL}/api/v1/streams/${MOVIE_ID}/variants/720p.m3u8`);
  check(variant, {
    "variant playlist returns 200": (r) => r.status === 200,
  });

  for (let index = 0; index < 5; index += 1) {
    const segment = http.get(
      `${BASE_URL}/api/v1/streams/${MOVIE_ID}/variants/720p/segments/${segmentName(index)}`,
    );

    check(segment, {
      [`segment ${index} returns 200`]: (r) => r.status === 200,
    });

    sleep(2);
  }
}
