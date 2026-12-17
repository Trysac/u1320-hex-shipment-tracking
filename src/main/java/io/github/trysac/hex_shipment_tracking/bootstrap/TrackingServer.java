package io.github.trysac.hex_shipment_tracking.bootstrap;

import io.github.trysac.hex_shipment_tracking.adapters.grpc.TrackingGrpc;
import io.github.trysac.hex_shipment_tracking.adapters.messaging.InMemoryEventPublisher;
import io.github.trysac.hex_shipment_tracking.adapters.persistence.InMemoryShipmentRepository;
import io.github.trysac.hex_shipment_tracking.application.CreateShipment;
import io.github.trysac.hex_shipment_tracking.application.RecordStatus;
import io.github.trysac.hex_shipment_tracking.application.TrackShipment;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.io.IOException;
import java.time.Clock;
import java.util.Objects;

/**
 * Composition root: wires the in-memory adapters to the use cases and exposes the tracking service
 * over the gRPC in-process transport.
 */
public final class TrackingServer implements AutoCloseable {

  private final Server server;
  private final ManagedChannel channel;
  private final CreateShipment createShipment;
  private final RecordStatus recordStatus;
  private final TrackShipment trackShipment;

  private TrackingServer(
      Server server,
      ManagedChannel channel,
      CreateShipment createShipment,
      RecordStatus recordStatus,
      TrackShipment trackShipment) {
    this.server = server;
    this.channel = channel;
    this.createShipment = createShipment;
    this.recordStatus = recordStatus;
    this.trackShipment = trackShipment;
  }

  /**
   * Starts an in-process tracking server with the default in-memory adapters.
   *
   * @param name the in-process server name
   * @return the started server
   * @throws IOException when the server cannot start
   * @throws NullPointerException when {@code name} is null
   */
  public static TrackingServer start(String name) throws IOException {
    Objects.requireNonNull(name, "name");
    Clock clock = Clock.systemUTC();
    InMemoryShipmentRepository repository = new InMemoryShipmentRepository();
    InMemoryEventPublisher events = new InMemoryEventPublisher();
    CreateShipment create = new CreateShipment(clock, repository, events);
    RecordStatus record = new RecordStatus(clock, repository, events);
    TrackShipment track = new TrackShipment(repository);
    Server server =
        InProcessServerBuilder.forName(name)
            .addService(TrackingGrpc.bindService(track))
            .build()
            .start();
    ManagedChannel channel = InProcessChannelBuilder.forName(name).build();
    return new TrackingServer(server, channel, create, record, track);
  }

  /**
   * Returns the channel a client uses to call the tracking service.
   *
   * @return the in-process channel
   */
  public ManagedChannel channel() {
    return channel;
  }

  /**
   * Returns the create use case.
   *
   * @return the wired create use case
   */
  public CreateShipment createShipment() {
    return createShipment;
  }

  /**
   * Returns the record use case.
   *
   * @return the wired record use case
   */
  public RecordStatus recordStatus() {
    return recordStatus;
  }

  /**
   * Returns the track use case.
   *
   * @return the wired track use case
   */
  public TrackShipment trackShipment() {
    return trackShipment;
  }

  @Override
  public void close() {
    channel.shutdownNow();
    server.shutdownNow();
  }
}
