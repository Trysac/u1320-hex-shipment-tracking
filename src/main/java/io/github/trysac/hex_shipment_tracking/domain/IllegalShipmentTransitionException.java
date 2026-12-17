package io.github.trysac.hex_shipment_tracking.domain;

import java.util.Objects;

/** Thrown when a {@link Shipment} is asked for a status transition its state machine forbids. */
public final class IllegalShipmentTransitionException extends TrackingException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param trackingId the tracking id of the shipment
   * @param from the current status
   * @param to the requested status
   * @throws NullPointerException when an argument is null
   */
  public IllegalShipmentTransitionException(
      TrackingId trackingId, ShipmentStatus from, ShipmentStatus to) {
    super(
        "shipment "
            + Objects.requireNonNull(trackingId, "trackingId").value()
            + " cannot transition from "
            + Objects.requireNonNull(from, "from")
            + " to "
            + Objects.requireNonNull(to, "to"));
  }

  @Override
  public String getCode() {
    return "illegal_shipment_transition";
  }
}
