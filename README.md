# Energy Trading Signal Monitor

> Real-time electricity market price ingestion and algorithmic trading signal detection.
> Built to demonstrate production-grade backend engineering in the energy trading domain.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-3.6-black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)
![Redis](https://img.shields.io/badge/Redis-7-red)
![Build](https://img.shields.io/github/actions/workflow/status/YOUR_USERNAME/energy-trading-monitor/ci.yml?label=CI)

---

## What This Does

This system simulates the core infrastructure of an algorithmic energy trading platform:

1. **Price simulator** generates realistic electricity spot prices for 5 European instruments (Germany, Netherlands, France, GB) using a mean-reverting random walk model (Ornstein-Uhlenbeck process), mirroring how EPEX SPOT prices behave
2. **Kafka producer** publishes price tick events keyed by instrument — preserving per-instrument ordering across partitions
3. **Kafka consumer** ingests ticks in a consumer group (horizontally scalable)
4. **Signal detection engine** calculates a rolling 1-hour moving average per instrument and generates typed trading signals when thresholds are crossed
5. **Redis cache** serves the latest price per instrument with a 5-second TTL — the hot read path for the dashboard
6. **PostgreSQL** persists the full price history and signal audit trail with Flyway-managed schema
7. **REST API** exposes prices, signals, and acknowledgement endpoints
8. **Prometheus + Grafana** scrape custom metrics (prices ingested, signals generated)
9. **Live dashboard** polls the API and renders an auto-refreshing trading terminal

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        Energy Markets                           │
│   DE_BASELOAD_H1  DE_PEAKLOAD_H1  NL_BASELOAD_H1  ...          │
└──────────────────────────┬──────────────────────────────────────┘
                           │ PriceSimulator (Ornstein-Uhlenbeck)
                           ▼
                   ┌───────────────┐
                   │  Apache Kafka │  topic: energy.price.ticks
                   │  3 partitions │  key: instrument (ordered per instrument)
                   └───────┬───────┘
                           │ @KafkaListener  consumer-group: energy-monitor-group
                           ▼
                 ┌──────────────────────┐
                 │  PriceIngestionService│
                 │  - Persist price tick │
                 │  - Calc 1h MA         │
                 │  - Detect BUY/SELL/   │
                 │    ALERT signals      │
                 │  - Emit Prometheus    │
                 │    metrics            │
                 └────────┬─────────────┘
                          │
             ┌────────────┼─────────────┐
             ▼            ▼             ▼
      ┌────────────┐  ┌───────┐  ┌────────────────┐
      │ PostgreSQL │  │ Redis │  │  Prometheus     │
      │ price hist │  │ 5s TTL│  │  /metrics       │
      │ signals    │  │ latest│  └────────┬───────┘
      └────────────┘  └───────┘           │
             │            │          ┌────▼───────┐
             └────────────┴──────────► REST API   │
                                     │ /api/v1/   │
                                     └────┬───────┘
                                          │
                                   ┌──────▼──────┐
                                   │  Dashboard  │
                                   │ (HTML + JS) │
                                   └─────────────┘
```

---

## Signal Detection Logic

| Signal | Condition | Example |
|--------|-----------|---------|
| `BUY`   | Price ≥ 12% below 1h moving average | Avg 100 EUR/MWh, current 85 → buy cheap |
| `SELL`  | Price ≥ 12% above 1h moving average | Avg 100 EUR/MWh, current 115 → sell high |
| `ALERT` | Price ≥ 20% deviation in either direction | Grid event, demand surge |

Confidence level (`LOW` / `MEDIUM` / `HIGH`) is determined by the magnitude of the deviation.

---

## Stack

| Layer | Technology | Why |
|-------|-----------|-----|
| Language | Java 21 | Virtual threads, records, pattern matching |
| Framework | Spring Boot 3.2 | Production-ready, standard in enterprise |
| Messaging | Apache Kafka | Durable, ordered, horizontally scalable event stream |
| Database | PostgreSQL 16 | ACID, partial indexes, window functions |
| Cache | Redis 7 | Sub-millisecond reads for hot price data |
| Migrations | Flyway | Reproducible schema across all environments |
| Mapping | MapStruct | Compile-time safe, zero-reflection DTO mapping |
| Metrics | Micrometer + Prometheus | `energy.prices.ingested`, `energy.signals.generated` |
| Visualisation | Grafana | Dashboards for prices ingested and signal rates |
| Tests | JUnit 5 + Mockito | BDD-style unit tests, `@WebMvcTest` slice tests |
| CI | GitHub Actions | Test → coverage → Docker build on every push |
| Container | Docker + Compose | One command to run the full stack |

---

## Quick Start

**Prerequisites:** Docker and Docker Compose

```bash
git clone https://github.com/YOUR_USERNAME/energy-trading-monitor
cd energy-trading-monitor
docker compose up --build
```

That's it. Docker Compose starts Zookeeper, Kafka, PostgreSQL, Redis, the application, Prometheus, and Grafana.

| Service | URL |
|---------|-----|
| REST API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Dashboard | Open `frontend/dashboard.html` in your browser |
| Kafka UI | http://localhost:8090 |
| Grafana | http://localhost:3000 (admin / admin) |
| Prometheus | http://localhost:9090 |

---

## API Reference

### Prices

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/prices` | Latest price for all instruments (Redis cached) |
| `GET` | `/api/v1/prices/{instrument}/latest` | Latest price for one instrument |
| `GET` | `/api/v1/prices/{instrument}/history` | Price history, paginated |
| `GET` | `/api/v1/prices/instruments` | List all tracked instruments |

### Signals

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/signals` | All signals, most recent first |
| `GET` | `/api/v1/signals/instrument/{instrument}` | Signals for one instrument |
| `GET` | `/api/v1/signals/unacknowledged` | Open signals awaiting review |
| `GET` | `/api/v1/signals/summary` | 24h counts + unacknowledged total |
| `PATCH` | `/api/v1/signals/{id}/acknowledge` | Mark signal as reviewed |

**Example — get latest prices:**
```bash
curl http://localhost:8080/api/v1/prices
```

**Example — get unacknowledged signals:**
```bash
curl http://localhost:8080/api/v1/signals/unacknowledged
```

---

## Running Tests

```bash
mvn verify
open target/site/jacoco/index.html
```

Test coverage includes:
- `PriceIngestionServiceTest` — 8 unit tests covering BUY/SELL/ALERT detection, confidence levels, and edge cases (no history, normal range)
- `SignalServiceTest` — 5 unit tests covering summary counts, acknowledge flow, and not-found handling
- `ControllerIntegrationTest` — `@WebMvcTest` slice tests covering HTTP response codes and error shapes

---

## Key Engineering Decisions

**Kafka message key = instrument name**
All price ticks for `DE_BASELOAD_H1` land on the same partition. This guarantees ordering per instrument without distributed coordination — a fundamental pattern in event-driven trading systems.

**Cache TTL = 5 seconds for latest prices**
The dashboard refreshes every 3 seconds. A 5-second TTL means at most one cache miss per instrument per refresh cycle. This trades negligible staleness for a dramatic reduction in database load.

**Partial index on `acknowledged = FALSE`**
As signals get acknowledged, they leave the index entirely. The index stays small regardless of total signal count — a real production technique for high-volume alert tables.

**`@Transactional(readOnly = true)` as default on services**
Declares read intent to the JPA provider. Hibernate skips dirty checking, the connection pool can route to a read replica, and it's impossible to accidentally write from a query method.

**Mean-reverting price simulation (Ornstein-Uhlenbeck)**
The simulator doesn't just add random noise — it models prices drifting back toward a long-run mean, with configurable volatility and occasional spike events. This produces realistic EUR/MWh series that look like EPEX SPOT data.

---

## Project Timeline

| Date | Milestone |
|------|-----------|
| Nov 2025 | Initial architecture, Kafka pipeline, signal detection |
| Dec 2025 | Redis caching layer, Flyway migrations, REST API |
| Dec 2025 | Prometheus metrics, Grafana dashboards, Docker Compose |
| Dec 2025 | Unit tests, CI pipeline, dashboard frontend |

---

## License

MIT
