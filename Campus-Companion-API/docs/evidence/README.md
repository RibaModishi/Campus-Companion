# Own API evidence

These JSON files document the shape of responses from **your Ktor API** (`Campus-Companion-API`). Use them with the Postman collection and live `/health` checks when demonstrating Part 2.

| File | Endpoint |
| :--- | :--- |
| [`health-response.json`](health-response.json) | `GET /health` when Firebase Admin credentials are present (`status: ok`) |
| [`health-response.live.json`](health-response.live.json) | Live capture without service-account file (`status: degraded`, HTTP 503) — still proves the Ktor process answers `/health` |
| [`locations-sample.json`](locations-sample.json) | `GET /api/locations` |
| [`weather-recommendation-sample.json`](weather-recommendation-sample.json) | `GET /api/recommendations/weather?mockCondition=RAIN` |
| [`events-weather-sample.json`](events-weather-sample.json) | `GET /api/recommendations/events-weather?mockCondition=RAIN` |

## Capture live evidence before submission

```bash
cd Campus-Companion-API
.\gradlew.bat run
# other terminal:
curl http://localhost:8090/health
curl "http://localhost:8090/api/locations"
curl "http://localhost:8090/api/recommendations/weather?mockCondition=RAIN"
curl "http://localhost:8090/api/recommendations/events-weather?mockCondition=RAIN"
```

Import [`../postman/CampusCompanion.postman_collection.json`](../../postman/CampusCompanion.postman_collection.json), run with Newman or Postman, and keep PNGs in [`../screenshots/`](../screenshots/).

Live response JSON used for the Postman-style captures is under [`newman/views/`](newman/views/). **Never commit** Newman HTML reports or `idtoken.txt` — they contain Bearer tokens.
