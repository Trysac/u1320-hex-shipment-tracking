# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- ### Added
- Shipment tracking with a hexagonal layout: a `Shipment` aggregate state machine (all 36 state pairs enforced), `CreateShipment`/`RecordStatus`/`TrackShipment` use cases, in-memory persistence and event-log adapters, and a protoc-free gRPC `tracking.Tracking` adapter that streams `Track` over the in-process transport.
- Initial project structure from the factory utility template.
