package io.github.trysac.hex_shipment_tracking.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the shipment aggregate and its state machine. */
class ShipmentTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2024-05-01T10:15:30Z"), ZoneOffset.UTC);

  @Test
  void createStartsAtCreatedAndRaisesShipmentCreated() {
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    assertEquals(ShipmentStatus.CREATED, shipment.status());
    assertEquals(1, shipment.history().size());
    List<ShipmentEvent> events = shipment.drainEvents();
    assertEquals(1, events.size());
    assertInstanceOf(ShipmentEvent.ShipmentCreated.class, events.get(0));
    assertTrue(shipment.drainEvents().isEmpty());
  }

  @Test
  void everyOneOfThe36StatePairsIsEnforced() {
    for (ShipmentStatus from : ShipmentStatus.values()) {
      for (ShipmentStatus to : ShipmentStatus.values()) {
        Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
        for (ShipmentStatus next : pathTo(from)) {
          shipment.recordStatus(next, CLOCK);
        }
        assertEquals(from, shipment.status());
        if (from.canTransitionTo(to)) {
          shipment.recordStatus(to, CLOCK);
          assertEquals(to, shipment.status());
        } else {
          IllegalShipmentTransitionException error =
              assertThrows(
                  IllegalShipmentTransitionException.class, () -> shipment.recordStatus(to, CLOCK));
          assertEquals("illegal_shipment_transition", error.getCode());
          assertEquals(from, shipment.status());
        }
      }
    }
  }

  private static List<ShipmentStatus> pathTo(ShipmentStatus target) {
    return switch (target) {
      case CREATED -> List.of();
      case PICKED_UP -> List.of(ShipmentStatus.PICKED_UP);
      case IN_TRANSIT -> List.of(ShipmentStatus.PICKED_UP, ShipmentStatus.IN_TRANSIT);
      case OUT_FOR_DELIVERY ->
          List.of(
              ShipmentStatus.PICKED_UP, ShipmentStatus.IN_TRANSIT, ShipmentStatus.OUT_FOR_DELIVERY);
      case DELIVERED ->
          List.of(
              ShipmentStatus.PICKED_UP,
              ShipmentStatus.IN_TRANSIT,
              ShipmentStatus.OUT_FOR_DELIVERY,
              ShipmentStatus.DELIVERED);
      case EXCEPTION ->
          List.of(ShipmentStatus.PICKED_UP, ShipmentStatus.IN_TRANSIT, ShipmentStatus.EXCEPTION);
    };
  }

  @Test
  void recordStatusAppendsToHistoryAndRaisesStatusRecorded() {
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    shipment.drainEvents();
    shipment.recordStatus(ShipmentStatus.PICKED_UP, CLOCK);
    assertEquals(2, shipment.history().size());
    assertEquals(ShipmentStatus.PICKED_UP, shipment.history().get(1).status());
    List<ShipmentEvent> events = shipment.drainEvents();
    assertEquals(1, events.size());
    assertInstanceOf(ShipmentEvent.StatusRecorded.class, events.get(0));
  }

  @Test
  void historyIsACopy() {
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    assertThrows(
        UnsupportedOperationException.class,
        () ->
            shipment
                .history()
                .add(new Shipment.StatusChange(ShipmentStatus.PICKED_UP, CLOCK.instant())));
  }

  @Test
  void rehydrateRebuildsAValidHistory() {
    TrackingId id = new TrackingId("PKG-1");
    List<Shipment.StatusChange> history =
        List.of(
            new Shipment.StatusChange(ShipmentStatus.CREATED, CLOCK.instant()),
            new Shipment.StatusChange(ShipmentStatus.PICKED_UP, CLOCK.instant()));
    Shipment shipment = Shipment.rehydrate(id, history);
    assertEquals(ShipmentStatus.PICKED_UP, shipment.status());
    assertEquals(2, shipment.history().size());
    assertTrue(shipment.drainEvents().isEmpty());
  }

  @Test
  void rehydrateRejectsBrokenHistories() {
    TrackingId id = new TrackingId("PKG-1");
    assertThrows(IllegalArgumentException.class, () -> Shipment.rehydrate(id, List.of()));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Shipment.rehydrate(
                id, List.of(new Shipment.StatusChange(ShipmentStatus.PICKED_UP, CLOCK.instant()))));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Shipment.rehydrate(
                id,
                List.of(
                    new Shipment.StatusChange(ShipmentStatus.CREATED, CLOCK.instant()),
                    new Shipment.StatusChange(ShipmentStatus.DELIVERED, CLOCK.instant()))));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Shipment.rehydrate(
                id,
                List.of(
                    new Shipment.StatusChange(ShipmentStatus.CREATED, CLOCK.instant()),
                    new Shipment.StatusChange(
                        ShipmentStatus.PICKED_UP, CLOCK.instant().minusSeconds(1)))));
  }

  @Test
  void statusChangeAndEventsRejectNulls() {
    TrackingId id = new TrackingId("PKG-1");
    Instant now = CLOCK.instant();
    assertThrows(NullPointerException.class, () -> new Shipment.StatusChange(null, now));
    assertThrows(
        NullPointerException.class, () -> new Shipment.StatusChange(ShipmentStatus.CREATED, null));
    assertThrows(NullPointerException.class, () -> new ShipmentEvent.ShipmentCreated(null, now));
    assertThrows(NullPointerException.class, () -> new ShipmentEvent.ShipmentCreated(id, null));
    assertThrows(
        NullPointerException.class,
        () -> new ShipmentEvent.StatusRecorded(null, ShipmentStatus.CREATED, now));
    assertThrows(NullPointerException.class, () -> new ShipmentEvent.StatusRecorded(id, null, now));
    assertThrows(
        NullPointerException.class,
        () -> new ShipmentEvent.StatusRecorded(id, ShipmentStatus.CREATED, null));
  }

  @Test
  void rejectsNullArguments() {
    assertThrows(NullPointerException.class, () -> Shipment.create(null, CLOCK));
    assertThrows(NullPointerException.class, () -> Shipment.create(new TrackingId("PKG-1"), null));
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    assertThrows(NullPointerException.class, () -> shipment.recordStatus(null, CLOCK));
    assertThrows(
        NullPointerException.class, () -> shipment.recordStatus(ShipmentStatus.PICKED_UP, null));
    assertThrows(
        NullPointerException.class,
        () ->
            Shipment.rehydrate(
                null, List.of(new Shipment.StatusChange(ShipmentStatus.CREATED, CLOCK.instant()))));
    assertThrows(
        NullPointerException.class, () -> Shipment.rehydrate(new TrackingId("PKG-1"), null));
    assertThrows(NullPointerException.class, () -> ShipmentStatus.CREATED.canTransitionTo(null));
  }
}
