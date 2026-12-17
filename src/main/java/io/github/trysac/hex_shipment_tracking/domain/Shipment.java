package io.github.trysac.hex_shipment_tracking.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The shipment aggregate root. It owns the status state machine: every status change goes through
 * {@link #recordStatus(ShipmentStatus, Clock)}, which enforces the legal transitions, appends to
 * the history and raises a {@link ShipmentEvent.StatusRecorded} domain event.
 */
public final class Shipment {

  /**
   * One entry of the status history of a shipment.
   *
   * @param status the recorded status
   * @param occurredAt when the status was recorded
   */
  public record StatusChange(ShipmentStatus status, Instant occurredAt) {

    /** Validates the change fields. */
    public StatusChange {
      Objects.requireNonNull(status, "status");
      Objects.requireNonNull(occurredAt, "occurredAt");
    }
  }

  private final TrackingId id;
  private final List<StatusChange> history;
  private final List<ShipmentEvent> pendingEvents = new ArrayList<>();
  private ShipmentStatus status;

  private Shipment(TrackingId id, List<StatusChange> history) {
    this.id = id;
    this.history = history;
    this.status = history.get(history.size() - 1).status();
  }

  /**
   * Creates a new shipment in the {@link ShipmentStatus#CREATED} status.
   *
   * @param id the tracking id of the new shipment
   * @param clock the source of the occurrence timestamp
   * @return the new aggregate, with a pending {@link ShipmentEvent.ShipmentCreated} event
   * @throws NullPointerException when an argument is null
   */
  public static Shipment create(TrackingId id, Clock clock) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(clock, "clock");
    List<StatusChange> history = new ArrayList<>();
    history.add(new StatusChange(ShipmentStatus.CREATED, clock.instant()));
    Shipment shipment = new Shipment(id, history);
    shipment.pendingEvents.add(new ShipmentEvent.ShipmentCreated(id, history.get(0).occurredAt()));
    return shipment;
  }

  /**
   * Rebuilds an aggregate from a persisted history, validating every invariant of the state machine
   * on the way.
   *
   * @param id the tracking id of the shipment
   * @param history the persisted history, oldest entry first
   * @return the rebuilt aggregate, without pending events
   * @throws IllegalArgumentException when the history violates any invariant
   * @throws NullPointerException when an argument is null
   */
  public static Shipment rehydrate(TrackingId id, List<StatusChange> history) {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(history, "history");
    if (history.isEmpty()) {
      throw new IllegalArgumentException("history must contain at least one status change");
    }
    List<StatusChange> copy = List.copyOf(history);
    if (copy.get(0).status() != ShipmentStatus.CREATED) {
      throw new IllegalArgumentException("history must start at CREATED");
    }
    for (int i = 1; i < copy.size(); i++) {
      StatusChange previous = copy.get(i - 1);
      StatusChange current = copy.get(i);
      if (!previous.status().canTransitionTo(current.status())) {
        throw new IllegalArgumentException("history contains a forbidden transition");
      }
      if (current.occurredAt().isBefore(previous.occurredAt())) {
        throw new IllegalArgumentException("history timestamps must not go backwards");
      }
    }
    return new Shipment(id, new ArrayList<>(copy));
  }

  /**
   * Records a new status, enforcing the state machine.
   *
   * @param newStatus the requested next status
   * @param clock the source of the occurrence timestamp
   * @throws IllegalShipmentTransitionException when the transition is forbidden; the aggregate is
   *     left unchanged
   * @throws NullPointerException when an argument is null
   */
  public void recordStatus(ShipmentStatus newStatus, Clock clock) {
    Objects.requireNonNull(newStatus, "newStatus");
    Objects.requireNonNull(clock, "clock");
    if (!status.canTransitionTo(newStatus)) {
      throw new IllegalShipmentTransitionException(id, status, newStatus);
    }
    StatusChange change = new StatusChange(newStatus, clock.instant());
    history.add(change);
    status = newStatus;
    pendingEvents.add(new ShipmentEvent.StatusRecorded(id, newStatus, change.occurredAt()));
  }

  /**
   * Returns the tracking id of the shipment.
   *
   * @return the tracking id
   */
  public TrackingId id() {
    return id;
  }

  /**
   * Returns the current status.
   *
   * @return the current status of the state machine
   */
  public ShipmentStatus status() {
    return status;
  }

  /**
   * Returns a copy of the full status history, oldest entry first.
   *
   * @return the status history, oldest first
   */
  public List<StatusChange> history() {
    return List.copyOf(history);
  }

  /**
   * Returns the pending domain events in the order the aggregate raised them, and clears them.
   *
   * @return the pending events, in raising order
   */
  public List<ShipmentEvent> drainEvents() {
    List<ShipmentEvent> drained = List.copyOf(pendingEvents);
    pendingEvents.clear();
    return drained;
  }
}
