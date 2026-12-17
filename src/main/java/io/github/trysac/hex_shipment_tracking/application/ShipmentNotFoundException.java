package io.github.trysac.hex_shipment_tracking.application;

import io.github.trysac.hex_shipment_tracking.domain.TrackingException;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.util.Objects;

/** Thrown when a use case is asked for a shipment that does not exist. */
public final class ShipmentNotFoundException extends TrackingException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the error.
   *
   * @param trackingId the tracking id that was not found
   * @throws NullPointerException when {@code trackingId} is null
   */
  public ShipmentNotFoundException(TrackingId trackingId) {
    super(
        "no shipment found for tracking id "
            + Objects.requireNonNull(trackingId, "trackingId").value());
  }

  @Override
  public String getCode() {
    return "shipment_not_found";
  }
}
