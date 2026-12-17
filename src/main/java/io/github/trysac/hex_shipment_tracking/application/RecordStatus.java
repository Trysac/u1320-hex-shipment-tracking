package io.github.trysac.hex_shipment_tracking.application;

import io.github.trysac.hex_shipment_tracking.application.port.DomainEventPublisher;
import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * Inbound use case: records a new status on an existing shipment, enforcing the aggregate's state
 * machine, and publishes the {@code StatusRecorded} domain event.
 */
public final class RecordStatus {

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
  public RecordStatus(Clock clock, ShipmentRepository repository, DomainEventPublisher events) {
    this.clock = Objects.requireNonNull(clock, "clock");
    this.repository = Objects.requireNonNull(repository, "repository");
    this.events = Objects.requireNonNull(events, "events");
  }

  /**
   * Records a new status on the shipment with the given tracking id.
   *
   * @param rawTrackingId the raw tracking id
   * @param newStatus the requested next status
   * @return the view of the recorded status
   * @throws ShipmentNotFoundException when no shipment has the tracking id
   * @throws io.github.trysac.hex_shipment_tracking.domain.IllegalShipmentTransitionException when
   *     the transition is forbidden
   * @throws NullPointerException when {@code newStatus} is null
   */
  public StatusUpdateView record(String rawTrackingId, ShipmentStatus newStatus) {
    Objects.requireNonNull(newStatus, "newStatus");
    TrackingId id = TrackingId.of(rawTrackingId);
    Shipment shipment = repository.find(id).orElseThrow(() -> new ShipmentNotFoundException(id));
    shipment.recordStatus(newStatus, clock);
    repository.save(shipment);
    events.publishAll(shipment.drainEvents());
    List<Shipment.StatusChange> history = shipment.history();
    return StatusUpdateView.of(id.value(), newStatus, history.get(history.size() - 1).occurredAt());
  }
}
