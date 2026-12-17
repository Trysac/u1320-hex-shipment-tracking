package io.github.trysac.hex_shipment_tracking.adapters.grpc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.trysac.hex_shipment_tracking.application.ShipmentNotFoundException;
import io.github.trysac.hex_shipment_tracking.application.StatusUpdateView;
import io.github.trysac.hex_shipment_tracking.application.TrackShipment;
import io.github.trysac.hex_shipment_tracking.domain.TrackingException;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.Deadline;
import io.grpc.MethodDescriptor;
import io.grpc.ServerServiceDefinition;
import io.grpc.Status;
import io.grpc.stub.ClientCalls;
import io.grpc.stub.ServerCalls;
import io.grpc.stub.StreamObserver;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Objects;

/**
 * The gRPC adapter of the tracking service. It defines the {@code tracking.Tracking} service and
 * its server-streaming {@code Track} method with hand-written method descriptors and a JSON
 * marshaller, so no protoc code generation is needed.
 */
public final class TrackingGrpc {

  /** The full service name of the tracking service. */
  public static final String SERVICE_NAME = "tracking.Tracking";

  private static final ObjectMapper JSON = new ObjectMapper();

  /**
   * The request of the {@code Track} method.
   *
   * @param trackingId the raw tracking id to stream
   */
  public record TrackRequest(String trackingId) {}

  /**
   * One streamed status update of the {@code Track} method.
   *
   * @param trackingId the tracking id of the shipment
   * @param status the recorded status
   * @param occurredAt when the status was recorded
   */
  public record TrackStatusUpdate(String trackingId, String status, String occurredAt) {}

  private TrackingGrpc() {}

  /**
   * Returns the method descriptor of the server-streaming {@code Track} method.
   *
   * @return the descriptor, with JSON marshallers for both directions
   */
  public static MethodDescriptor<TrackRequest, TrackStatusUpdate> trackMethod() {
    return MethodDescriptor.<TrackRequest, TrackStatusUpdate>newBuilder()
        .setType(MethodDescriptor.MethodType.SERVER_STREAMING)
        .setFullMethodName(MethodDescriptor.generateFullMethodName(SERVICE_NAME, "Track"))
        .setRequestMarshaller(jsonMarshaller(TrackRequest.class))
        .setResponseMarshaller(jsonMarshaller(TrackStatusUpdate.class))
        .build();
  }

  /**
   * Binds the {@code Track} method to a {@link TrackShipment} use case.
   *
   * @param trackShipment the use case that streams the status history
   * @return the service definition to add to a gRPC server
   * @throws NullPointerException when {@code trackShipment} is null
   */
  public static ServerServiceDefinition bindService(TrackShipment trackShipment) {
    Objects.requireNonNull(trackShipment, "trackShipment");
    return ServerServiceDefinition.builder(SERVICE_NAME)
        .addMethod(
            trackMethod(),
            ServerCalls.asyncServerStreamingCall(
                (TrackRequest request, StreamObserver<TrackStatusUpdate> observer) ->
                    handle(request, observer, trackShipment)))
        .build();
  }

  /**
   * Calls the {@code Track} method on the given channel.
   *
   * @param channel the channel to the tracking service
   * @param trackingId the raw tracking id
   * @param deadline the call deadline, or null for no deadline
   * @return an iterator over the streamed status updates
   * @throws NullPointerException when {@code channel} or {@code trackingId} is null
   */
  public static Iterator<TrackStatusUpdate> track(
      Channel channel, String trackingId, Deadline deadline) {
    Objects.requireNonNull(channel, "channel");
    Objects.requireNonNull(trackingId, "trackingId");
    CallOptions options =
        deadline == null ? CallOptions.DEFAULT : CallOptions.DEFAULT.withDeadline(deadline);
    return ClientCalls.blockingServerStreamingCall(
        channel, trackMethod(), options, new TrackRequest(trackingId));
  }

  /** Returns a JSON marshaller for the given record type. */
  static <T> MethodDescriptor.Marshaller<T> jsonMarshaller(Class<T> type) {
    return new MethodDescriptor.Marshaller<>() {

      @Override
      public InputStream stream(T value) {
        try {
          return new ByteArrayInputStream(JSON.writeValueAsBytes(value));
        } catch (JsonProcessingException e) {
          throw new IllegalStateException("serializing the gRPC payload failed", e);
        }
      }

      @Override
      public T parse(InputStream stream) {
        try (InputStream in = stream) {
          return JSON.readValue(in, type);
        } catch (IOException e) {
          throw new IllegalArgumentException("the gRPC payload is not valid JSON", e);
        }
      }
    };
  }

  private static void handle(
      TrackRequest request, StreamObserver<TrackStatusUpdate> observer, TrackShipment useCase) {
    try {
      for (StatusUpdateView view : useCase.track(request.trackingId())) {
        observer.onNext(
            new TrackStatusUpdate(view.trackingId(), view.status(), view.occurredAt().toString()));
      }
      observer.onCompleted();
    } catch (ShipmentNotFoundException e) {
      observer.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asException());
    } catch (TrackingException | IllegalArgumentException e) {
      observer.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asException());
    }
  }
}
