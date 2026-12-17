# hex-shipment-tracking

Shipment tracking with domain-driven design: the `Shipment` aggregate is a strict state machine, and
a protoc-free gRPC adapter (`tracking.Tracking` / `Track`, server streaming) streams its status
updates to clients.

## Why

Tracking services usually accept impossible status jumps and leak them to clients. Here the state
machine lives in the domain aggregate: the only legal transitions are
`CREATED -> PICKED_UP -> IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED` plus
`IN_TRANSIT <-> EXCEPTION`, and every other pair throws `IllegalShipmentTransitionException`.
The gRPC adapter only streams the recorded history.

## Usage

```java
try (TrackingServer server = TrackingServer.start("tracking-demo")) {
  server.createShipment().create("PKG-1001");
  server.recordStatus().record("PKG-1001", ShipmentStatus.PICKED_UP);
  TrackingGrpc.track(server.channel(), "PKG-1001", null)
      .forEachRemaining(update -> System.out.println(update.status()));
}
```

## Public API

| Layer | Element |
|---|---|
| Domain | `Shipment`, `TrackingId`, `ShipmentStatus`, `ShipmentEvent`, `IllegalShipmentTransitionException` |
| Application | `CreateShipment`, `RecordStatus`, `TrackShipment`; ports `ShipmentRepository`, `DomainEventPublisher` |
| Adapters | `TrackingGrpc` (gRPC `tracking.Tracking`), `InMemoryShipmentRepository`, `InMemoryEventPublisher` |
| Bootstrap | `TrackingServer` (in-process wiring) |

## How to verify

```bash
mvn test                 # unit, property, ArchUnit and in-process gRPC tests
java scripts/Check.java  # every gate: format, lint, tests with coverage, docs, secret scan
```

## License

MIT
