package io.github.trysac.hex_shipment_tracking.adapters.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.trysac.hex_shipment_tracking.application.TrackShipment;
import io.github.trysac.hex_shipment_tracking.application.port.ShipmentRepository;
import io.github.trysac.hex_shipment_tracking.bootstrap.TrackingServer;
import io.github.trysac.hex_shipment_tracking.domain.Shipment;
import io.github.trysac.hex_shipment_tracking.domain.ShipmentStatus;
import io.github.trysac.hex_shipment_tracking.domain.TrackingId;
import io.grpc.Deadline;
import io.grpc.ManagedChannel;
import io.grpc.MethodDescriptor;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Integration tests of the gRPC adapter over the in-process transport. */
class TrackingGrpcTest {

  @Test
  void trackStreamsEachStatusUpdateInOrder() throws Exception {
    try (TrackingServer server = TrackingServer.start("ordered-test")) {
      server.createShipment().create("PKG-1001");
      server.recordStatus().record("PKG-1001", ShipmentStatus.PICKED_UP);
      server.recordStatus().record("PKG-1001", ShipmentStatus.IN_TRANSIT);
      server.recordStatus().record("PKG-1001", ShipmentStatus.OUT_FOR_DELIVERY);
      server.recordStatus().record("PKG-1001", ShipmentStatus.DELIVERED);
      List<String> statuses = new ArrayList<>();
      TrackingGrpc.track(server.channel(), "PKG-1001", null)
          .forEachRemaining(update -> statuses.add(update.status()));
      assertEquals(
          List.of("CREATED", "PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"), statuses);
    }
  }

  @Test
  void unknownTrackingIdEndsTheStreamWithNotFound() throws Exception {
    try (TrackingServer server = TrackingServer.start("not-found-test")) {
      StatusRuntimeException error =
          assertThrows(
              StatusRuntimeException.class,
              () -> TrackingGrpc.track(server.channel(), "MISS-404", null).next());
      assertEquals(Status.NOT_FOUND.getCode(), error.getStatus().getCode());
    }
  }

  @Test
  void malformedTrackingIdIsRejectedAsInvalidArgument() throws Exception {
    try (TrackingServer server = TrackingServer.start("invalid-argument-test")) {
      StatusRuntimeException error =
          assertThrows(
              StatusRuntimeException.class,
              () -> TrackingGrpc.track(server.channel(), "abc", null).next());
      assertEquals(Status.INVALID_ARGUMENT.getCode(), error.getStatus().getCode());
    }
  }

  @Test
  void deadlineOf200MillisecondsEndsTheCallWithDeadlineExceeded() throws Exception {
    CountDownLatch release = new CountDownLatch(1);
    ShipmentRepository blocking =
        new ShipmentRepository() {
          @Override
          public Optional<Shipment> find(TrackingId id) {
            try {
              release.await();
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
            return Optional.empty();
          }

          @Override
          public void save(Shipment shipment) {}
        };
    ExecutorService executor = Executors.newCachedThreadPool();
    Server server =
        InProcessServerBuilder.forName("deadline-test")
            .executor(executor)
            .addService(TrackingGrpc.bindService(new TrackShipment(blocking)))
            .build()
            .start();
    ManagedChannel channel = InProcessChannelBuilder.forName("deadline-test").build();
    try {
      StatusRuntimeException error =
          assertThrows(
              StatusRuntimeException.class,
              () ->
                  TrackingGrpc.track(
                          channel, "PKG-1001", Deadline.after(200, TimeUnit.MILLISECONDS))
                      .next());
      assertEquals(Status.DEADLINE_EXCEEDED.getCode(), error.getStatus().getCode());
    } finally {
      release.countDown();
      channel.shutdownNow();
      server.shutdownNow();
      executor.shutdownNow();
    }
  }

  @Test
  void trackMethodIsAServerStreamingJsonMethod() {
    MethodDescriptor<TrackingGrpc.TrackRequest, TrackingGrpc.TrackStatusUpdate> method =
        TrackingGrpc.trackMethod();
    assertEquals("tracking.Tracking/Track", method.getFullMethodName());
    assertEquals(MethodDescriptor.MethodType.SERVER_STREAMING, method.getType());
  }

  @Test
  void jsonMarshallerRoundTripsPayloads() {
    MethodDescriptor.Marshaller<TrackingGrpc.TrackRequest> request =
        TrackingGrpc.jsonMarshaller(TrackingGrpc.TrackRequest.class);
    InputStream stream = request.stream(new TrackingGrpc.TrackRequest("PKG-1001"));
    assertEquals(new TrackingGrpc.TrackRequest("PKG-1001"), request.parse(stream));
    MethodDescriptor.Marshaller<TrackingGrpc.TrackStatusUpdate> update =
        TrackingGrpc.jsonMarshaller(TrackingGrpc.TrackStatusUpdate.class);
    InputStream updateStream =
        update.stream(
            new TrackingGrpc.TrackStatusUpdate("PKG-1001", "CREATED", "2024-05-01T10:15:30Z"));
    assertEquals(
        new TrackingGrpc.TrackStatusUpdate("PKG-1001", "CREATED", "2024-05-01T10:15:30Z"),
        update.parse(updateStream));
  }

  @Test
  void jsonMarshallerRejectsMalformedPayloads() {
    MethodDescriptor.Marshaller<TrackingGrpc.TrackRequest> request =
        TrackingGrpc.jsonMarshaller(TrackingGrpc.TrackRequest.class);
    assertThrows(
        RuntimeException.class,
        () -> request.parse(new ByteArrayInputStream("not json".getBytes(StandardCharsets.UTF_8))));
  }

  @Test
  void rejectsNullArguments() throws Exception {
    assertThrows(NullPointerException.class, () -> TrackingGrpc.track(null, "PKG-1001", null));
    assertThrows(NullPointerException.class, () -> TrackingGrpc.bindService(null));
    try (TrackingServer server = TrackingServer.start("null-test")) {
      assertThrows(
          NullPointerException.class, () -> TrackingGrpc.track(server.channel(), null, null));
    }
  }
}
