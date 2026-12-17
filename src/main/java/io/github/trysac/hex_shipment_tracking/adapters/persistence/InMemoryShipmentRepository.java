package io.github.trysac.hex_shipment_tracking.adapters.persistence;

import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Outbound adapter: an in-memory {@link ShipmentRepository} with a bounded number of entries. When
 * the capacity is reached, saving a new tracking id evicts the oldest entry.
 */
public final class InMemoryShipmentRepository implements ShipmentRepository {

  /** The default capacity of the store. */
  public static final int DEFAULT_MAX_ENTRIES = 1024;

  private final int maxEntries;
  private final Map<TrackingId, List<Shipment.StatusChange>> histories = new LinkedHashMap<>();

  /** Creates a store with the default capacity. */
  public InMemoryShipmentRepository() {
    this(DEFAULT_MAX_ENTRIES);
  }

  /**
   * Creates a store with the given capacity.
   *
   * @param maxEntries the maximum number of tracked shipments kept in memory
   * @throws IllegalArgumentException when {@code maxEntries} is not positive
   */
  public InMemoryShipmentRepository(int maxEntries) {
    if (maxEntries < 1) {
      throw new IllegalArgumentException("maxEntries must be positive");
    }
    this.maxEntries = maxEntries;
  }

  /**
   * Finds a shipment by tracking id.
   *
   * @param id the tracking id
   * @return an independent copy of the shipment, or empty when it does not exist
   * @throws NullPointerException when {@code id} is null
   */
  @Override
  public synchronized Optional<Shipment> find(TrackingId id) {
    Objects.requireNonNull(id, "id");
    List<Shipment.StatusChange> history = histories.get(id);
    return history == null ? Optional.empty() : Optional.of(Shipment.rehydrate(id, history));
  }

  /**
   * Saves the shipment, creating or replacing it.
   *
   * @param shipment the aggregate to persist
   * @throws NullPointerException when {@code shipment} is null
   */
  @Override
  public synchronized void save(Shipment shipment) {
    Objects.requireNonNull(shipment, "shipment");
    TrackingId id = shipment.id();
    if (!histories.containsKey(id) && histories.size() >= maxEntries) {
      Iterator<TrackingId> eldest = histories.keySet().iterator();
      if (eldest.hasNext()) {
        histories.remove(eldest.next());
      }
    }
    histories.put(id, shipment.history());
  }
}
