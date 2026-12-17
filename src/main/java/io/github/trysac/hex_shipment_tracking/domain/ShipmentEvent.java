package io.github.trysac.hex_shipment_tracking.domain;

import java.time.Instant;
import java.util.Objects;

/** Domain events raised by the {@link Shipment} aggregate; use cases publish them after saving. */
public sealed interface ShipmentEvent {

  /**
   * Raised when a shipment is created.
   *
   * @param trackingId the tracking id of the new shipment
   * @param occurredAt when the shipment was created
   */
  record ShipmentCreated(TrackingId trackingId, Instant occurredAt) implements ShipmentEvent {

    /** Validates the event fields. */
    public ShipmentCreated {
      Objects.requireNonNull(trackingId, "trackingId");
      Objects.requireNonNull(occurredAt, "occurredAt");
    }
  }

  /**
   * Raised when a shipment records a new status.
   *
   * @param trackingId the tracking id of the shipment
   * @param status the recorded status
   * @param occurredAt when the status was recorded
   */
  record StatusRecorded(TrackingId trackingId, ShipmentStatus status, Instant occurredAt)
      implements ShipmentEvent {

    /** Validates the event fields. */
    public StatusRecorded {
      Objects.requireNonNull(trackingId, "trackingId");
      Objects.requireNonNull(status, "status");
      Objects.requireNonNull(occurredAt, "occurredAt");
    }
  }
}
