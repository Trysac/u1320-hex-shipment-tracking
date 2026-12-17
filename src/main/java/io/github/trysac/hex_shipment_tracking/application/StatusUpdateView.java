package io.github.trysac.hex_shipment_tracking.application;

import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import java.time.Instant;
import java.util.Objects;

/**
 * A read model of one status change of a shipment, returned by the use cases and streamed to the
 * clients by the inbound adapters.
 *
 * @param trackingId the tracking id of the shipment
 * @param status the recorded status
 * @param occurredAt when the status was recorded
 */
public record StatusUpdateView(String trackingId, String status, Instant occurredAt) {

  /** Validates the view fields. */
  public StatusUpdateView {
    Objects.requireNonNull(trackingId, "trackingId");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(occurredAt, "occurredAt");
  }

  /**
   * Builds the view of a status change.
   *
   * @param trackingId the tracking id of the shipment
   * @param status the recorded status
   * @param occurredAt when the status was recorded
   * @return the validated view
   * @throws NullPointerException when an argument is null
   */
  public static StatusUpdateView of(String trackingId, ShipmentStatus status, Instant occurredAt) {
    return new StatusUpdateView(trackingId, status.name(), occurredAt);
  }
}
