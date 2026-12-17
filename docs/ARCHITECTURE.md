# Architecture

Hexagonal architecture in a single Maven module: the four layers are top-level packages under
`io.github.trysac.hex_shipment_tracking`.

| Package | Layer | May import |
|---|---|---|
| `...domain` | Domain model | JDK only |
| `...application` | Use cases and ports | `domain` |
| `...adapters` | Inbound gRPC, outbound persistence and messaging | `application`, `domain` |
| `...bootstrap` | Composition root | every layer |

## Decisions

- **Single-module packages as layers.** The factory build file is fixed to one Maven module, so the
  layers are top-level packages instead of Maven modules. ArchUnit tests in
  `src/test/java/io/github/trysac/hex_shipment_tracking/arch/ArchitectureTest.java` enforce the
  inward dependencies, the framework-free domain and that ports are interfaces.
- **Chosen adapters.** Inbound: a protoc-free gRPC adapter (`tracking.Tracking`, server-streaming
  `Track`) built from hand-written method descriptors and a Jackson JSON marshaller; plain
  grpc-java replaces Micronaut because the fixed build file has no annotation-processor setup (see
  the ADR). Outbound: an in-memory shipment repository and an in-memory event log, both with a
  bounded capacity and oldest-first eviction.
- **Event handling.** Aggregates raise domain events (a sealed interface of records); the use cases
  drain them after a successful save and publish them through the `DomainEventPublisher` port, so
  no adapter can forget or forge them and no caller's failure can affect another.

## Test tiers

Domain and application tests are plain JUnit 5 / jqwik tests with hand-written fakes and injected
fixed clocks. The gRPC adapter tests run against the in-process transport, need no network, no
Docker and no external service. ArchUnit tests mirror the rule set of the layering table above.
