package io.github.trysac.hex_shipment_tracking.application;

import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.util.List;
import java.util.Objects;

/**
 * Inbound use case: returns the full status history of a shipment, oldest entry first, so inbound
 * adapters can stream it to their clients.
 */
public final class TrackShipment {

  private final ShipmentRepository repository;

  /**
   * Wires the use case.
   *
   * @param repository the persistence port
   * @throws NullPointerException when {@code repository} is null
   */
  public TrackShipment(ShipmentRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository");
  }

  /**
   * Returns the ordered status history of the shipment with the given tracking id.
   *
   * @param rawTrackingId the raw tracking id
   * @return the status updates, oldest first
   * @throws ShipmentNotFoundException when no shipment has the tracking id
   * @throws IllegalArgumentException when the tracking id is malformed
   */
  public List<StatusUpdateView> track(String rawTrackingId) {
    TrackingId id = TrackingId.of(rawTrackingId);
    Shipment shipment = repository.find(id).orElseThrow(() -> new ShipmentNotFoundException(id));
    return shipment.history().stream()
        .map(change -> StatusUpdateView.of(id.value(), change.status(), change.occurredAt()))
        .toList();
  }
}
