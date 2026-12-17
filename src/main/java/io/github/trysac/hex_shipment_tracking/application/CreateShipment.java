package io.github.trysac.hex_shipment_tracking.application;

import io.github.trysac.hex_shipment_tracking.application.port.DomainEventPublisher;
import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.time.Clock;
import java.util.Objects;

/**
 * Inbound use case: creates a new shipment in the {@code CREATED} status and publishes the {@code
 * ShipmentCreated} domain event.
 */
public final class CreateShipment {

  private final Clock clock;
  private final ShipmentRepository repository;
  private final DomainEventPublisher events;

  /**
   * Wires the use case.
   *
   * @param clock the source of the occurrence timestamps
   * @param repository the persistence port
   * @param events the event publication port
   * @throws NullPointerException when an argument is null
   */
  public CreateShipment(Clock clock, ShipmentRepository repository, DomainEventPublisher events) {
    this.clock = Objects.requireNonNull(clock, "clock");
    this.repository = Objects.requireNonNull(repository, "repository");
    this.events = Objects.requireNonNull(events, "events");
  }

  /**
   * Creates a shipment.
   *
   * @param rawTrackingId the raw tracking id
   * @return the view of the created status
   * @throws IllegalArgumentException when the tracking id is malformed
   */
  public StatusUpdateView create(String rawTrackingId) {
    TrackingId id = TrackingId.of(rawTrackingId);
    Shipment shipment = Shipment.create(id, clock);
    repository.save(shipment);
    events.publishAll(shipment.drainEvents());
    return StatusUpdateView.of(
        id.value(), shipment.status(), shipment.history().get(0).occurredAt());
  }
}
