# energy-trading-monitor

Real-time electricity market monitor built for fun and learning — and because energy markets are genuinely interesting.

Watches live price feeds across European instruments, detects when something unusual happens, and tells you about it before the moment passes.

---

## what it does

Prices move. Sometimes predictably, sometimes not. This system watches five European electricity instruments in real time, builds a rolling picture of what "normal" looks like, and fires a signal the moment prices diverge meaningfully from that baseline.

Everything is persisted, everything is observable, and the whole stack spins up with one command.

---

## stack

Java · Spring Boot · Apache Kafka · PostgreSQL · Redis · Docker · Prometheus · Grafana

---

## run it

```bash
docker compose up --build
```

That's it.

---

## things worth looking at once it's running

- `http://localhost:8080/api/v1/prices` — live prices
- `http://localhost:8080/api/v1/signals` — what the system has noticed
- `http://localhost:8080/swagger-ui.html` — full API
- `http://localhost:3000` — Grafana dashboards
- `http://localhost:8090` — Kafka UI

---

## questions?

Happy to walk through any part of it.
