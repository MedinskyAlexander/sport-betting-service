# sport-betting-service

> Event-driven sports betting settlement microservice built with Spring Boot 3.5, Apache Kafka, and Apache RocketMQ.

## Overview

`sport-betting-service` accepts bet placements via REST, listens for event outcome notifications, matches outcomes to open bets, and publishes per-bet settlement events. The settlement result (WON / LOST) is determined by comparing the bettor's predicted winner against the actual event winner.

The service uses **Kafka** for internal event streaming (`event-outcomes` topic) and **RocketMQ** for downstream settlement messaging (`bet-settlements` topic). Bet data is persisted in an H2 in-memory database.

## Architecture — Message Flow

```
HTTP POST /api/v1/events/outcome
        │
        ▼
EventOutcomeController ──► EventOutcomeClient ──► Kafka [event-outcomes]
                                                          │
                                              EventOutcomeListener (Kafka consumer)
                                                          │
                                              BetService.findByEventId()  ──► H2 DB
                                                          │
                                              BetSettlementClient ──► RocketMQ [bet-settlements]
                                                          │
                                              BetSettlementListener (RocketMQ consumer)
                                                          │
                                              log "Bet {id} settled: WON / LOST"

─ ─ Seeding flow (test data) ─ ─
HTTP POST /api/v1/bets ──► BetController ──► BetService.save() ──► H2 DB
```

## Tech Stack

| Technology | Version | Role |
|---|---|---|
| Java | 25 | Runtime |
| Spring Boot | 3.5 | Application framework |
| Apache Kafka | 7.6.0 (Confluent) | Internal event streaming |
| Apache RocketMQ | 5.2.0 | Inter-service async messaging |
| Spring Data JPA / H2 | — | Bet persistence (in-memory) |
| MapStruct | 1.6.3 | DTO ↔ entity mapping |
| Lombok | — | Boilerplate reduction |
| Maven | 3.9+ | Build tool |

## Prerequisites

- **JDK 25**
- **Maven 3.9+**
- **Docker + Docker Compose** (for Kafka and RocketMQ)
- **`jq`** (for the manual test scripts)

## Getting Started

### 1. Start infrastructure

```bash
docker compose up -d
```

| Service | Image | Port |
|---|---|---|
| Zookeeper | confluentinc/cp-zookeeper:7.6.0 | 2181 |
| Kafka | confluentinc/cp-kafka:7.6.0 | 9092 |
| RocketMQ NameServer | apache/rocketmq:5.2.0 | 9876 |
| RocketMQ Broker | apache/rocketmq:5.2.0 | 10911, 10909 |
| RocketMQ Console | styletang/rocketmq-console-ng | 8080 |

### 2. Build and run the service

```bash
# Compile
mvn compile

# Run (port 8081)
mvn spring-boot:run
```

## REST API

### Seed a bet (test data)

```http
POST /api/v1/bets
Content-Type: application/json

{
  "userId": 1,
  "eventId": 42,
  "eventMarketId": 100,
  "eventWinnerId": 7,
  "betAmount": 50.00
}
```

**Response:** `200 OK` — the persisted `Bet` entity with generated `betId`.

---

### Publish an event outcome (triggers settlement)

```http
POST /api/v1/events/outcome
Content-Type: application/json

{
  "eventId": 42,
  "eventName": "Manchester United vs Arsenal",
  "eventWinnerId": 7
}
```

**Response:** `200 OK` — the message is published to Kafka asynchronously.

All fields are required. `eventName` must be non-blank. Returns `400 Bad Request` on validation failure.

## Testing

### Unit / Integration tests

```bash
mvn test
```

Runs the Spring context-load test and any unit tests. Requires no external infrastructure (H2 is embedded).

### Manual end-to-end tests

Requires the service and Docker infrastructure to be running.

#### Happy path — WON / LOST settlement

```bash
# Seed three bets: users 1 and 2 bet on winner 7, user 3 bets on winner 3
curl -s -X POST http://localhost:8081/api/v1/bets \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"eventId":42,"eventMarketId":100,"eventWinnerId":7,"betAmount":50.00}' | jq .

curl -s -X POST http://localhost:8081/api/v1/bets \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"eventId":42,"eventMarketId":100,"eventWinnerId":7,"betAmount":120.00}' | jq .

curl -s -X POST http://localhost:8081/api/v1/bets \
  -H "Content-Type: application/json" \
  -d '{"userId":3,"eventId":42,"eventMarketId":101,"eventWinnerId":3,"betAmount":25.00}' | jq .

# Publish outcome: winner = 7
curl -s -X POST http://localhost:8081/api/v1/events/outcome \
  -H "Content-Type: application/json" \
  -d '{"eventId":42,"eventName":"Manchester United vs Arsenal","eventWinnerId":7}' \
  -w "HTTP %{http_code}\n"
```

**Expected service logs:**
```
Bet 1 settled: WON
Bet 2 settled: WON
Bet 3 settled: LOST
```

#### Validation errors — expect `400 Bad Request`

```bash
# Missing eventId
curl -s -X POST http://localhost:8081/api/v1/events/outcome \
  -H "Content-Type: application/json" \
  -d '{"eventName":"Test","eventWinnerId":7}' | jq .

# Blank eventName
curl -s -X POST http://localhost:8081/api/v1/events/outcome \
  -H "Content-Type: application/json" \
  -d '{"eventId":42,"eventName":"","eventWinnerId":7}' | jq .

# Negative betAmount
curl -s -X POST http://localhost:8081/api/v1/bets \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"eventId":42,"eventMarketId":100,"eventWinnerId":7,"betAmount":-10.00}' | jq .
```

#### No-match — event with no bets

```bash
curl -s -X POST http://localhost:8081/api/v1/events/outcome \
  -H "Content-Type: application/json" \
  -d '{"eventId":999,"eventName":"Real Madrid vs Bayern","eventWinnerId":1}' \
  -w "HTTP %{http_code}\n"
```

**Expected service log:**
```
WARN EventOutcomeListener : No bets found for eventId=999
```

No RocketMQ messages are sent.

## Configuration

Key settings in `src/main/resources/application.yaml`:

| Key | Default | Description |
|---|---|---|
| `server.port` | `8081` | HTTP port |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker |
| `rocketmq.name-server` | `localhost:9876` | RocketMQ name server |
| `app.kafka-topics.event-outcomes` | `event-outcomes` | Kafka topic for event outcomes |
| `app.rocketmq-topics.bet-settlements` | `bet-settlements` | RocketMQ topic for settlement events |
| `spring.datasource.url` | `jdbc:h2:mem:betting-db` | H2 in-memory DB (reset on restart) |

## Further Reading

- [docs/architecture.md](docs/architecture.md) — full component catalogue, sequence diagrams, idempotency strategy, and design decisions
