# yugo-tracking

Live bus positions over MQTT and WebSocket.

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 4.0](https://img.shields.io/badge/Spring_Boot-4.0-6DB33F?logo=springboot&logoColor=white)
![PostGIS](https://img.shields.io/badge/PostGIS-4169E1?logo=postgresql&logoColor=white)
![MQTT](https://img.shields.io/badge/MQTT-660066?logo=mqtt&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-green)

`yugo-tracking` ingests GPS fixes from [yugo-tracker-firmware](https://github.com/yugo-org/yugo-tracker-firmware) devices or [yugo-simulator](https://github.com/yugo-org/yugo-simulator), stores them, pushes them to live maps, and records how long buses take between stops. [yugo-journey-planner](https://github.com/yugo-org/yugo-journey-planner) uses those segment times for ETAs.

[Yugo overview](https://github.com/yugo-org) · [Architecture](https://github.com/yugo-org#architecture) · [Run the platform](https://github.com/yugo-org/yugo-infra)

## Architecture

```mermaid
flowchart LR
    D[Tracker / simulator] -->|MQTT| B[MQTT broker]
    B --> K[yugo-tracking]
    D -->|HTTP| K
    K -->|route stops| R[yugo-route]
    K -->|STOMP / SockJS| M[Live maps]
    G[yugo-routing] -->|segment stats| K
    K --> DB[(PostGIS)]
```

## Features

- Position and health messages from `yugo/tracking/bus/+/position` and `.../health`
- HTTP ingest as an alternative to MQTT
- Live updates on `/topic/positions/{routeId}` via the `/ws/tracking/positions` endpoint
- Stop dwell and segment detection, with live stats and baselines
- GPS device registration, vehicle linking and position history

## Tech stack

Java 21, Spring Boot 4.0, Spring WebSocket, Eclipse Paho, Spring Data JPA, Hibernate Spatial, Flyway, PostGIS, Redis, Eureka, OpenFeign, springdoc-openapi.

## Getting started

### Prerequisites

- JDK 21
- PostgreSQL with PostGIS, Redis and an MQTT broker
- `yugo-route` and `yugo-eureka` for segment detection

### Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://.../yugodb?currentSchema=yugo_tracking,public` (see config) | JDBC URL |
| `DB_USERNAME` | required | Database user |
| `DB_PASSWORD` | required | Database password |
| `MQTT_BROKER_URL` | `tcp://localhost:1883` | Broker |
| `MQTT_USERNAME / MQTT_PASSWORD` | empty | Broker credentials |
| `REDIS_HOST / REDIS_PORT` | `localhost` / `6379` | Redis |
| `YUGO_TRACKING_DEVICE_KEY` | empty (no check) | Required value of `X-Device-Key` for HTTP ingest |
| `EUREKA_HOST` | `yugo-eureka` | Eureka host |
| `EUREKA_USER / EUREKA_PASSWORD` | set your own | Eureka credentials |

### Run

```bash
git clone https://github.com/yugo-org/yugo-tracking
cd yugo-tracking
./mvnw spring-boot:run
```

The service listens on port `8087`; Swagger UI is at `/docs`.

The Dockerfile expects the parent directory as build context, with `yugo-commons` and `yugo-tracking` side by side:

```bash
docker build -f yugo-tracking/Dockerfile -t yugo-tracking .
```

## API

All paths are under `/api/v1/tracking`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/positions` | HTTP position ingest |
| GET/POST/PATCH | `/devices` | Manage GPS devices |
| GET | `/devices/{busId}/positions` | Position history |
| GET | `/buses`, `/positions` | Fleet and latest positions |
| GET | `/buses/{routeId}/positions`, `/buses/{busId}/position`, `/vehicles/{vehicleId}/position` | Current positions |
| POST | `/buses/{busId}/assign` | Assign a bus to a route |
| DELETE | `/buses/{busId}/state` | Reset detection state |
| GET | `/segment/stats`, `/segment/baselines` | Segment timings |

Example position message:

```json
{"schema":"yugo.tracking.position.v1","busId":"<bus-id>","ts":"2026-01-01T08:00:00Z",
 "lat":27.7059,"lon":85.3155,"speedMps":6.5,"headingDeg":90,"hdop":0.9,"sats":10}
```

## Project layout

```
src/main/java/com/yugo/tracking/
  mqtt/  service/       # ingest, detection, broadcast
  controller/  client/
  model/  repository/  dto/  config/
src/main/resources/
  application.yml
  db/migration/
```

## Part of Yugo

Yugo is a smart public transit platform for Kathmandu: NFC/QR fare payment and live bus tracking. See all repositories at [github.com/yugo-org](https://github.com/yugo-org).

## License

[MIT](LICENSE)
