package io.github.trysac.hex_shipment_tracking.domain;

import java.util.Objects;

/**
 * The six statuses of the shipment state machine. The only legal transitions are {@code CREATED ->
 * PICKED_UP -> IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED} plus {@code IN_TRANSIT <-> EXCEPTION};
 * every other pair is forbidden.
 */
public enum ShipmentStatus {
  /** The shipment exists but has not been handed to a carrier yet. */
  CREATED,
  /** The carrier has picked the shipment up. */
  PICKED_UP,
  /** The shipment is moving between facilities. */
  IN_TRANSIT,
  /** The shipment is on the vehicle that performs the final delivery. */
  OUT_FOR_DELIVERY,
  /** The shipment reached the consignee. */
  DELIVERED,
  /** Something went wrong in transit; the shipment can return to {@link #IN_TRANSIT}. */
  EXCEPTION;

  /**
   * Tells whether the state machine allows moving from this status to {@code target}.
   *
   * @param target the requested next status
   * @return true when the transition is legal
   * @throws NullPointerException when {@code target} is null
   */
  public boolean canTransitionTo(ShipmentStatus target) {
    Objects.requireNonNull(target, "target");
    return switch (this) {
      case CREATED -> target == PICKED_UP;
      case PICKED_UP -> target == IN_TRANSIT;
      case IN_TRANSIT -> target == OUT_FOR_DELIVERY || target == EXCEPTION;
      case OUT_FOR_DELIVERY -> target == DELIVERED;
      case DELIVERED -> false;
      case EXCEPTION -> target == IN_TRANSIT;
    };
  }
}
