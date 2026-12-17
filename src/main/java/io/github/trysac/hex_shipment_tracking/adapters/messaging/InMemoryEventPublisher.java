package io.github.trysac.hex_shipment_tracking.adapters.messaging;

import io.github.trysac.hex_shipment_tracking.application.port.DomainEventPublisher;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Outbound adapter: an in-memory {@link DomainEventPublisher} that keeps a bounded event log. When
 * the capacity is reached, the oldest event is evicted.
 */
public final class InMemoryEventPublisher implements DomainEventPublisher {

  /** The default capacity of the event log. */
  public static final int DEFAULT_MAX_EVENTS = 1024;

  private final int maxEvents;
  private final Deque<ShipmentEvent> events = new ArrayDeque<>();

  /** Creates a publisher with the default capacity. */
  public InMemoryEventPublisher() {
    this(DEFAULT_MAX_EVENTS);
  }

  /**
   * Creates a publisher with the given capacity.
   *
   * @param maxEvents the maximum number of events kept in the log
   * @throws IllegalArgumentException when {@code maxEvents} is not positive
   */
  public InMemoryEventPublisher(int maxEvents) {
    if (maxEvents < 1) {
      throw new IllegalArgumentException("maxEvents must be positive");
    }
    this.maxEvents = maxEvents;
  }

  /**
   * Publishes the events, in the order the aggregate raised them.
   *
   * @param newEvents the events to publish
   * @throws NullPointerException when {@code newEvents} is null or contains a null event
   */
  @Override
  public synchronized void publishAll(List<ShipmentEvent> newEvents) {
    Objects.requireNonNull(newEvents, "newEvents");
    for (ShipmentEvent event : newEvents) {
      events.addLast(Objects.requireNonNull(event, "event"));
      while (events.size() > maxEvents) {
        events.removeFirst();
      }
    }
  }

  /**
   * Returns a copy of the event log, oldest event first.
   *
   * @return the logged events, oldest first
   */
  public synchronized List<ShipmentEvent> events() {
    return List.copyOf(events);
  }
}
