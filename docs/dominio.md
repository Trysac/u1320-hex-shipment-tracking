# Domain model

The ubiquitous language, the aggregates with their invariants, and the context map. (The file name
is kept from the factory template; the content is English.)

## Ubiquitous language

| Term | Meaning |
|---|---|
| Shipment | One tracked consignment; the aggregate root. |
| Tracking id | The public identifier of a shipment: uppercase letters, digits and inner dashes, at most 64 characters. |
| Status | One of `CREATED`, `PICKED_UP`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERED`, `EXCEPTION`. |
| Status change | A status together with the instant it was recorded; the history of a shipment. |
| Domain event | `ShipmentCreated` or `StatusRecorded`, raised by the aggregate and published after saving. |
| Port | An interface the application layer owns and the adapters implement (`ShipmentRepository`, `DomainEventPublisher`). |

## Shipment aggregate

Invariants, all enforced inside `Shipment` itself:

1. A shipment starts at `CREATED`; the history is never empty and always starts at `CREATED`.
2. The only legal transitions are `CREATED -> PICKED_UP -> IN_TRANSIT -> OUT_FOR_DELIVERY ->
   DELIVERED` and `IN_TRANSIT <-> EXCEPTION`. Every other pair throws
   `IllegalShipmentTransitionException` and leaves the aggregate unchanged.
3. History timestamps never go backwards.
4. Domain events are raised by the aggregate itself; draining them is destructive, so no caller
   can observe or replay another caller's events.

## Tracking id value object

`TrackingId` is an immutable record: non-blank, at most 64 characters, matching
`[A-Z0-9][A-Z0-9-]*`; anything else throws `IllegalArgumentException`.

## Context map

```
clients --gRPC Track (server streaming)--> adapters.grpc.TrackingGrpc
                                             |
                                             v
                             application.TrackShipment (use case)
                                             |
                         application.port.ShipmentRepository (outbound)
                                             |
             adapters.persistence.InMemoryShipmentRepository
```

`CreateShipment` and `RecordStatus` are the write-side use cases; `TrackShipment` is the read side.
All three depend only on the domain and the ports, never on an adapter.
