package io.github.trysac.hex_shipment_tracking.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.trysac.hex_shipment_tracking.application.port.DomainEventPublisher;
import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentEvent;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Tests of the use cases with hand-written fakes of the ports. */
class UseCasesTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2024-05-01T10:15:30Z"), ZoneOffset.UTC);

  private final FakeRepository repository = new FakeRepository();
  private final FakePublisher events = new FakePublisher();
  private final CreateShipment createShipment = new CreateShipment(CLOCK, repository, events);
  private final RecordStatus recordStatus = new RecordStatus(CLOCK, repository, events);
  private final TrackShipment trackShipment = new TrackShipment(repository);

  @Test
  void createShipmentReturnsCreatedViewAndPublishesShipmentCreated() {
    StatusUpdateView view = createShipment.create("PKG-1001");
    assertEquals("PKG-1001", view.trackingId());
    assertEquals("CREATED", view.status());
    assertEquals(Instant.parse("2024-05-01T10:15:30Z"), view.occurredAt());
    assertEquals(1, events.published.size());
    assertInstanceOf(ShipmentEvent.ShipmentCreated.class, events.published.get(0));
    assertTrue(repository.store.containsKey(new TrackingId("PKG-1001")));
  }

  @Test
  void recordStatusAppendsTheUpdateAndPublishesStatusRecorded() {
    createShipment.create("PKG-1001");
    StatusUpdateView view = recordStatus.record("PKG-1001", ShipmentStatus.PICKED_UP);
    assertEquals("PICKED_UP", view.status());
    assertInstanceOf(ShipmentEvent.StatusRecorded.class, events.published.get(1));
    List<StatusUpdateView> history = trackShipment.track("PKG-1001");
    assertEquals(
        List.of("CREATED", "PICKED_UP"), history.stream().map(StatusUpdateView::status).toList());
  }

  @Test
  void recordStatusRejectsUnknownShipments() {
    ShipmentNotFoundException error =
        assertThrows(
            ShipmentNotFoundException.class,
            () -> recordStatus.record("MISS-1", ShipmentStatus.PICKED_UP));
    assertEquals("shipment_not_found", error.getCode());
  }

  @Test
  void trackRejectsUnknownShipments() {
    ShipmentNotFoundException error =
        assertThrows(ShipmentNotFoundException.class, () -> trackShipment.track("MISS-1"));
    assertEquals("shipment_not_found", error.getCode());
  }

  @Test
  void rejectsMalformedTrackingIds() {
    assertThrows(IllegalArgumentException.class, () -> createShipment.create("abc"));
    assertThrows(
        IllegalArgumentException.class, () -> recordStatus.record("abc", ShipmentStatus.PICKED_UP));
    assertThrows(IllegalArgumentException.class, () -> trackShipment.track("abc"));
  }

  @Test
  void statusUpdateViewRejectsNulls() {
    assertThrows(
        NullPointerException.class, () -> new StatusUpdateView(null, "CREATED", CLOCK.instant()));
    assertThrows(
        NullPointerException.class, () -> new StatusUpdateView("PKG-1", null, CLOCK.instant()));
    assertThrows(NullPointerException.class, () -> new StatusUpdateView("PKG-1", "CREATED", null));
  }

  @Test
  void rejectsNullArguments() {
    assertThrows(NullPointerException.class, () -> recordStatus.record("PKG-1001", null));
    assertThrows(NullPointerException.class, () -> new CreateShipment(null, repository, events));
    assertThrows(NullPointerException.class, () -> new CreateShipment(CLOCK, null, events));
    assertThrows(NullPointerException.class, () -> new CreateShipment(CLOCK, repository, null));
    assertThrows(NullPointerException.class, () -> new RecordStatus(null, repository, events));
    assertThrows(NullPointerException.class, () -> new RecordStatus(CLOCK, null, events));
    assertThrows(NullPointerException.class, () -> new RecordStatus(CLOCK, repository, null));
    assertThrows(NullPointerException.class, () -> new TrackShipment(null));
  }

  private static final class FakeRepository implements ShipmentRepository {

    final Map<TrackingId, Shipment> store = new HashMap<>();

    @Override
    public Optional<Shipment> find(TrackingId id) {
      return Optional.ofNullable(store.get(id));
    }

    @Override
    public void save(Shipment shipment) {
      store.put(shipment.id(), shipment);
    }
  }

  private static final class FakePublisher implements DomainEventPublisher {

    final List<ShipmentEvent> published = new ArrayList<>();

    @Override
    public void publishAll(List<ShipmentEvent> newEvents) {
      published.addAll(newEvents);
    }
  }
}
