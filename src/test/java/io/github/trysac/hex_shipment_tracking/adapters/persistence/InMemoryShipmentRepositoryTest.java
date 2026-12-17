package io.github.trysac.hex_shipment_tracking.adapters.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Tests of the in-memory repository adapter. */
class InMemoryShipmentRepositoryTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2024-05-01T10:15:30Z"), ZoneOffset.UTC);

  @Test
  void savesAndFindsShipments() {
    InMemoryShipmentRepository repository = new InMemoryShipmentRepository();
    Shipment shipment = Shipment.create(new TrackingId("PKG-1"), CLOCK);
    shipment.recordStatus(ShipmentStatus.PICKED_UP, CLOCK);
    repository.save(shipment);
    Shipment found = repository.find(new TrackingId("PKG-1")).orElseThrow();
    assertEquals(ShipmentStatus.PICKED_UP, found.status());
    assertEquals(2, found.history().size());
    assertTrue(repository.find(new TrackingId("MISS-1")).isEmpty());
  }

  @Test
  void findReturnsAnIndependentCopy() {
    InMemoryShipmentRepository repository = new InMemoryShipmentRepository();
    repository.save(Shipment.create(new TrackingId("PKG-1"), CLOCK));
    Shipment found = repository.find(new TrackingId("PKG-1")).orElseThrow();
    found.recordStatus(ShipmentStatus.PICKED_UP, CLOCK);
    assertEquals(
        ShipmentStatus.CREATED, repository.find(new TrackingId("PKG-1")).orElseThrow().status());
  }

  @Test
  void evictsTheOldestEntryBeyondMaxEntries() {
    InMemoryShipmentRepository repository = new InMemoryShipmentRepository(2);
    repository.save(Shipment.create(new TrackingId("PKG-1"), CLOCK));
    repository.save(Shipment.create(new TrackingId("PKG-2"), CLOCK));
    repository.save(Shipment.create(new TrackingId("PKG-3"), CLOCK));
    assertTrue(repository.find(new TrackingId("PKG-1")).isEmpty());
    assertTrue(repository.find(new TrackingId("PKG-2")).isPresent());
    assertTrue(repository.find(new TrackingId("PKG-3")).isPresent());
  }

  @Test
  void rejectsInvalidArguments() {
    assertThrows(IllegalArgumentException.class, () -> new InMemoryShipmentRepository(0));
    InMemoryShipmentRepository repository = new InMemoryShipmentRepository();
    assertThrows(NullPointerException.class, () -> repository.find(null));
    assertThrows(NullPointerException.class, () -> repository.save(null));
  }
}
