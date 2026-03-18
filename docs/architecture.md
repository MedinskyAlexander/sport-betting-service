# Technical Architecture — Sports Betting Settlement Trigger Service

> **Assignment:** Kafka & RocketMQ — BE Home Assignment (Sporty Group)
> **Stack:** Java 25 · Spring Boot 3.5 · spring-kafka · rocketmq-spring-boot-starter 2.3.5 · JPA / H2 · Lombok · MapStruct

---

## 1. High-Level Message Flow

```
                   ┌──────────────────────────────────────────────────────────────┐
                   │                  sport-betting-service                        │
                   │                                                               │
  HTTP             │  ┌──────────────────────┐                                    │
  POST             │  │  EventOutcomeController│                                   │
  /api/v1/events/  │  │  (api/)               │                                   │
  outcome ────────►│  └──────────┬───────────┘                                   │
                   │             │ EventOutcomeEvent                               │
                   │  ┌──────────▼───────────┐                                   │
                   │  │  EventOutcomeClient   │                                   │
                   │  │  (service/)           │                                   │
                   │  └──────────┬───────────┘                                   │
                   │             │ KafkaTemplate.send()                           │
                   └─────────────┼──────────────────────────────────────────────-┘
                                 │
                    Kafka topic: event-outcomes
                                 │
                   ┌─────────────▼────────────────────────────────────────────────┐
                   │                  sport-betting-service                        │
                   │                                                               │
                   │  ┌──────────────────────┐    findByEventId(eventId)          │
                   │  │  EventOutcomeListener │──────────────────────────────┐    │
                   │  │  @KafkaListener       │                              │    │
                   │  │  (api/)               │   ┌──────────────────────┐   │    │
                   │  └──────────┬────────────┘   │  BetService          │◄──┘    │
                   │             │ List<Bet>       │  (service/)          │        │
                   │             │ (one message    └──────────────────────┘        │
                   │             │  per bet)            │ JPA                      │
                   │  ┌──────────▼────────────┐   ┌────▼─────────────────┐        │
                   │  │  BetSettlementClient  │   │  BetRepository       │        │
                   │  │  (service/)           │   │  H2 in-memory DB     │        │
                   │  └──────────┬────────────┘   └──────────────────────┘        │
                   │             │ RocketMQTemplate.convertAndSend()               │
                   └─────────────┼──────────────────────────────────────────────-┘
                                 │
                   RocketMQ topic: bet-settlements
                                 │
                   ┌─────────────▼────────────────────────────────────────────────┐
                   │                  sport-betting-service                        │
                   │                                                               │
                   │  ┌────────────────────────────────────────────────────────┐  │
                   │  │  BetSettlementListener                                  │  │
                   │  │  @RocketMQMessageListener(topic = "bet-settlements")    │  │
                   │  │  (api/)                                                  │  │
                   │  │                                                          │  │
                   │  │  compare bet.eventWinnerId == event.eventWinnerId        │  │
                   │  │  → log "Bet {betId} settled: WON / LOST"                │  │
                   │  └────────────────────────────────────────────────────────┘  │
                   │                                                               │
                   └──────────────────────────────────────────────────────────────┘

  ─ ─ ─ Supporting flow (test-data seeding) ─ ─ ─

  HTTP POST /api/v1/bets
  → BetController → BetService.save() → BetRepository (H2)
```

---

## 2. Component Catalogue

### 2.1 API Layer (`com.sport.betting.api`)

| Component | Type | Responsibility |
|-----------|------|---------------|
| `EventOutcomeController` | `@RestController` | Accepts `POST /api/v1/events/outcome`, validates request, delegates to `EventOutcomeClient` |
| `EventOutcomeListener` | `@KafkaListener` | Consumes `event-outcomes`; calls `BetService.findByEventId()`; publishes one `BetSettlementEvent` per matched bet via `BetSettlementClient`; acknowledges Kafka offset only after all sends succeed |
| `BetSettlementListener` | `@RocketMQMessageListener` | Consumes `bet-settlements`; compares `bet.eventWinnerId` vs `event.eventWinnerId`; logs `WON` or `LOST` |
| `BetController` | `@RestController` | `POST /api/v1/bets` — seeding endpoint; not part of settlement flow |

### 2.2 Service Layer (`com.sport.betting.service`)

| Component | Type | Responsibility |
|-----------|------|---------------|
| `EventOutcomeClient` | `@Service` | Wraps `KafkaTemplate`; publishes `EventOutcomeEvent` to `event-outcomes` topic |
| `BetSettlementClient` | `@Service` | Wraps `RocketMQTemplate`; publishes `BetSettlementEvent` to `bet-settlements` topic |
| `BetService` | `@Service` | Business operations: `save(Bet)`, `findByEventId(Long)` |

### 2.3 Repository Layer (`com.sport.betting.repository`)

| Component | Type | Responsibility |
|-----------|------|---------------|
| `BetRepository` | `JpaRepository` | `findByEventId(Long eventId)` — returns all bets with matching event |
| `Bet` | `@Entity` | Persistence model — exactly 6 spec fields + audit timestamps |

### 2.4 Mapper Layer (`com.sport.betting.service.mapper`)

| Component | Method | Mapping |
|-----------|--------|---------|
| `BetMapper` | `toSettlement(Bet bet, EventOutcomeEvent outcome)` | `Bet` + `EventOutcomeEvent` → `BetSettlementEvent` |

---

## 3. Event & DTO Schemas

### 3.1 `EventOutcomeEvent` (Kafka payload)
```java
// api/dto/EventOutcomeDto.java
public record EventOutcomeEvent(
    @NotNull Long   eventId,
    @NotBlank String eventName,
    @NotNull Long   eventWinnerId
) {}
```

### 3.2 `BetSettlementEvent` (RocketMQ payload)
```java
// api/dto/BetSettlementEvent.java
public record BetSettlementEvent(
    Long      betId,
    Long      userId,
    Long      eventId,
    String    eventName,
    Long      eventMarketId,
    Long      betWinnerId,    // the winner the bettor predicted
    Long      eventWinnerId,  // the actual winner from the outcome
    BigDecimal betAmount
) {}
```

> **Note:** `betWinnerId` is `Bet.eventWinnerId` (what the user bet on);
> `eventWinnerId` is `EventOutcomeEvent.eventWinnerId` (the actual result).
> The consumer compares these two to determine WON/LOST.

### 3.3 `Bet` Entity (unchanged from spec)
```java
// repository/entity/Bet.java
@Entity
public class Bet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long       betId;
    Long       userId;
    Long       eventId;
    Long       eventMarketId;
    Long       eventWinnerId;   // what the user bet on
    BigDecimal betAmount;
    // + @CreationTimestamp / @UpdateTimestamp audit fields
}
```

---

## 4. Messaging Topology

### 4.1 Kafka

| Topic | Direction | Producer | Consumer | Payload |
|-------|-----------|----------|----------|---------|
| `event-outcomes` | Internal | `EventOutcomeClient` | `EventOutcomeListener` | `EventOutcomeEvent` (JSON) |

Config keys (`application.yaml`):
```yaml
app:
  kafka-topics:
    event-outcomes: event-outcomes
```

### 4.2 RocketMQ

| Topic | Direction | Producer | Consumer | Payload |
|-------|-----------|----------|----------|---------|
| `bet-settlements` | Internal | `BetSettlementClient` | `BetSettlementListener` | `BetSettlementEvent` (JSON) |

Config keys (`application.yaml`):
```yaml
app:
  rocketmq-topics:
    bet-settlements: bet-settlements
```

---

## 5. REST API

### 5.1 Publish Event Outcome
```
POST /api/v1/events/outcome
Content-Type: application/json

{
  "eventId": 42,
  "eventName": "Manchester United vs Arsenal",
  "eventWinnerId": 7
}

→ 202 Accepted
```

### 5.2 Create Bet (seeding / test data)
```
POST /api/v1/bets
Content-Type: application/json

{
  "userId": 1,
  "eventId": 42,
  "eventMarketId": 100,
  "eventWinnerId": 7,
  "betAmount": 50.00
}

→ 201 Created
{
  "betId": 1,
  "userId": 1,
  "eventId": 42,
  ...
}
```

---

## 6. Package Structure (final)

```
com.sport.betting
├── api/
│   ├── BetController.java                  (existing — seed bets)
│   ├── EventOutcomeController.java         (NEW — UC1: publish outcome)
│   ├── EventOutcomeListener.java           (NEW — UC2+3+4: Kafka consumer + match + send)
│   ├── BetSettlementListener.java          (NEW — UC5: RocketMQ consumer)
│   └── dto/
│       ├── BetCreateDto.java               (existing)
│       ├── EventOutcomeEvent.java          (NEW — Kafka payload)
│       └── BetSettlementEvent.java         (was empty TODO → populated)
├── service/
│   ├── BetService.java                     (existing + findByEventId)
│   ├── EventOutcomeClient.java             (NEW — Kafka producer wrapper)
│   ├── BetSettlementClient.java            (NEW — RocketMQ producer wrapper)
│   └── mapper/
│       └── BetMapper.java                  (existing + toSettlement method)
├── repository/
│   ├── BetRepository.java                  (existing + findByEventId query)
│   └── entity/
│       └── Bet.java                        (existing — no changes)
└── BettingServiceApplication.java          (existing)
```

**Removed:**
- `BetListener.java` — superseded by `EventOutcomeListener`
- `SettledEventListener.java` — superseded by `BetSettlementListener`
- `BetProcessorClient.java` — superseded by `EventOutcomeClient` + `BetSettlementClient`
- `BetEvent.java` DTO — superseded by `EventOutcomeEvent`

---

## 7. Layering Rules (enforced)

```
API (Controller / Listener)
  ↓  may call
Service (BetService, EventOutcomeClient, BetSettlementClient)
  ↓  may call
Repository (BetRepository)
```

- `EventOutcomeListener` calls `BetService.findByEventId()` and `BetSettlementClient.send()` — both are service-layer beans. No direct repository access from listeners.
- `BetSettlementListener` is a pure consumer — it has no dependencies except `@Slf4j`.

---

## 8. Idempotency Strategy

| Scenario | Behaviour |
|----------|-----------|
| `event-outcomes` message redelivered | `BetService.findByEventId()` returns the same list; same N messages sent to `bet-settlements` — identical to original delivery |
| `bet-settlements` message redelivered | `BetSettlementListener` logs again — harmless (no DB write, no side effects beyond logging) |
| No bets found for `eventId` | `EventOutcomeListener` logs a warning and acknowledges — no RocketMQ messages sent |

Kafka manual commit (offset acknowledged only after all RocketMQ sends) ensures at-least-once delivery without creating phantom bets.

---

## 9. Infrastructure (Docker Compose)

| Service | Image | Port |
|---------|-------|------|
| Zookeeper | confluentinc/cp-zookeeper:7.6.0 | 2181 |
| Kafka | confluentinc/cp-kafka:7.6.0 | 9092 |
| RocketMQ NameServer | apache/rocketmq:5.2.0 | 9876 |
| RocketMQ Broker | apache/rocketmq:5.2.0 | 10911, 10909 |
| RocketMQ Console | apacherocketmq/rocketmq-dashboard | 8080 |

Start with: `docker compose up -d`

---

## 10. Configuration Reference (`application.yaml`)

```yaml
spring:
  application:
    name: betting-service
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      enable-auto-commit: false          # manual ack in EventOutcomeListener
      max-poll-records: 50
      auto-offset-reset: latest
      group-id: betting-service
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
  jpa:
    hibernate:
      ddl-auto: create-drop              # H2 in-memory reset on restart
    show-sql: false

rocketmq:
  name-server: localhost:9876
  producer:
    group: betting-service
    send-message-timeout: 3000

app:
  kafka-topics:
    event-outcomes: event-outcomes       # UC1–3
  rocketmq-topics:
    bet-settlements: bet-settlements     # UC4–5
```

---

## 11. Sequence Diagram — Happy Path

```
Client          EventOutcomeController   EventOutcomeClient   Kafka[event-outcomes]
  │─── POST ──────────────►│                    │                    │
  │              validate  │                    │                    │
  │                        │── send(event) ────►│                    │
  │                        │                    │── publish ────────►│
  │◄── 202 Accepted ───────│                    │                    │

EventOutcomeListener        BetService      BetRepository    BetSettlementClient   RocketMQ[bet-settlements]
       │◄── consume ──────────────────────────────────────────────────────────────────────│ (Kafka)
       │── findByEventId(42) ──►│                │                    │                  │
       │                        │── findBy ─────►│                    │                  │
       │                        │◄── [Bet1, Bet2]│                    │                  │
       │◄── [Bet1, Bet2] ───────│                │                    │                  │
       │── send(BetSettlementEvent for Bet1) ──────────────────────►  │                  │
       │                                                               │── publish ──────►│
       │── send(BetSettlementEvent for Bet2) ──────────────────────►  │                  │
       │                                                               │── publish ──────►│
       │── acknowledge() (Kafka offset commit)                         │                  │

BetSettlementListener
       │◄── consume BetSettlementEvent(Bet1) ─────────────────────────────────────────────│
       │    bet.betWinnerId(7) == event.eventWinnerId(7) → log "Bet 1 settled: WON"
       │◄── consume BetSettlementEvent(Bet2) ─────────────────────────────────────────────│
       │    bet.betWinnerId(3) != event.eventWinnerId(7) → log "Bet 2 settled: LOST"
```

---

## 12. Design Decisions Log

| Decision | Rationale |
|----------|-----------|
| No `BetStatus` field | Not in spec (6 fields only); YAGNI |
| One RocketMQ message per bet | Keeps consumer stateless; natural unit of work |
| Manual Kafka ack after all sends | Guarantees at-least-once without losing events |
| Separate `EventOutcomeClient` and `BetSettlementClient` | SRP — each class wraps one messaging system; testable independently |
| Mapper handles `Bet` + `EventOutcomeEvent` → `BetSettlementEvent` | No mapping logic in listeners; DRY via MapStruct |
| Topic names in `application.yaml` only | DRY — no string literals in Java; swap environments via config |
| `BetListener` / `SettledEventListener` removed | They implement a different topology (bet-creation forwarding, not outcome settlement); keeping them would contradict the spec flow |
