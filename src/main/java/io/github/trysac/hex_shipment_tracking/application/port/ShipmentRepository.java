package io.github.trysac.hex_shipment_tracking.application.port;

import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import java.util.Optional;

/**
 * Outbound port: persistence of {@link Shipment} aggregates. Implementations live in the adapters
 * layer; the application layer only sees this interface.
 */
public interface ShipmentRepository {

  /**
   * Finds a shipment by tracking id.
   *
   * @param id the tracking id
   * @return the shipment, or empty when it does not exist
   */
  Optional<Shipment> find(TrackingId id);

  /**
   * Saves the shipment, creating or replacing it.
   *
   * @param shipment the aggregate to persist
   */
  void save(Shipment shipment);
}
