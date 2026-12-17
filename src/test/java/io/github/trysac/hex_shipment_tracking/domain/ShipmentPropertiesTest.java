package io.github.trysac.hex_shipment_tracking.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/** Property tests of the state machine invariants. */
class ShipmentPropertiesTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2024-05-01T10:15:30Z"), ZoneOffset.UTC);

  @Property
  void historyAlwaysMatchesTheAppliedTransitions(
      @ForAll("transitions") List<ShipmentStatus> transitions) {
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    int applied = 0;
    for (ShipmentStatus next : transitions) {
      if (shipment.status().canTransitionTo(next)) {
        shipment.recordStatus(next, CLOCK);
        applied++;
      } else {
        assertThrows(
            IllegalShipmentTransitionException.class, () -> shipment.recordStatus(next, CLOCK));
      }
    }
    assertEquals(applied + 1, shipment.history().size());
  }

  @Property
  void noStatusTransitionsToItself(@ForAll("statuses") ShipmentStatus status) {
    assertFalse(status.canTransitionTo(status));
  }

  @Provide
  Arbitrary<List<ShipmentStatus>> transitions() {
    return Arbitraries.of(ShipmentStatus.class).list().ofMaxSize(25);
  }

  @Provide
  Arbitrary<ShipmentStatus> statuses() {
    return Arbitraries.of(ShipmentStatus.class);
  }
}
