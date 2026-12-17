package io.github.trysac.hex_shipment_tracking.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Tests of the tracking id value object. */
class TrackingIdTest {

  @Test
  void acceptsValidIds() {
    assertEquals("PKG-1001", TrackingId.of("PKG-1001").value());
    assertEquals("A", TrackingId.of("A").value());
    assertEquals("9", TrackingId.of("9").value());
    assertEquals(64, TrackingId.of("A".repeat(64)).value().length());
  }

  @Test
  void rejectsMalformedIds() {
    assertThrows(NullPointerException.class, () -> TrackingId.of(null));
    String[] malformed = {"", "   ", "abc", "-PKG", "PKG 1", "PKG_1", "A".repeat(65)};
    for (String bad : malformed) {
      assertThrows(IllegalArgumentException.class, () -> TrackingId.of(bad), bad);
    }
  }
}
