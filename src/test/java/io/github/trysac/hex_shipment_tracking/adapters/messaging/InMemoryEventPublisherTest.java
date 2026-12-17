package io.github.trysac.hex_shipment_tracking.adapters.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_shipment_tracking.domain.ShipmentEvent;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the in-memory event log adapter. */
class InMemoryEventPublisherTest {

  private static final Instant FIRST = Instant.parse("2024-05-01T10:15:30Z");
  private static final Instant SECOND = Instant.parse("2024-05-01T11:00:00Z");

  @Test
  void keepsEventsInPublicationOrder() {
    InMemoryEventPublisher publisher = new InMemoryEventPublisher();
    ShipmentEvent created = new ShipmentEvent.ShipmentCreated(new TrackingId("PKG-1"), FIRST);
    ShipmentEvent recorded =
        new ShipmentEvent.StatusRecorded(new TrackingId("PKG-1"), ShipmentStatus.PICKED_UP, SECOND);
    publisher.publishAll(List.of(created, recorded));
    assertEquals(List.of(created, recorded), publisher.events());
  }

  @Test
  void evictsTheOldestEventBeyondMaxEvents() {
    InMemoryEventPublisher publisher = new InMemoryEventPublisher(2);
    ShipmentEvent first = new ShipmentEvent.ShipmentCreated(new TrackingId("PKG-1"), FIRST);
    ShipmentEvent second =
        new ShipmentEvent.StatusRecorded(new TrackingId("PKG-1"), ShipmentStatus.PICKED_UP, SECOND);
    ShipmentEvent third =
        new ShipmentEvent.StatusRecorded(
            new TrackingId("PKG-1"), ShipmentStatus.IN_TRANSIT, SECOND.plusSeconds(60));
    publisher.publishAll(List.of(first, second, third));
    assertEquals(List.of(second, third), publisher.events());
  }

  @Test
  void rejectsInvalidArguments() {
    assertThrows(IllegalArgumentException.class, () -> new InMemoryEventPublisher(0));
    InMemoryEventPublisher publisher = new InMemoryEventPublisher();
    assertThrows(NullPointerException.class, () -> publisher.publishAll(null));
    assertThrows(
        NullPointerException.class, () -> publisher.publishAll(Collections.singletonList(null)));
  }
}
