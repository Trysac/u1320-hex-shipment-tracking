package io.github.trysac.hex_shipment_tracking.application.port;

import io.github.trysac.hex_shipment_tracking.domain.ShipmentEvent;
import java.util.List;

/** Outbound port: publication of the domain events raised by the aggregates. */
public interface DomainEventPublisher {

  /**
   * Publishes the events, in the order the aggregate raised them.
   *
   * @param events the events to publish
   */
  void publishAll(List<ShipmentEvent> events);
}
