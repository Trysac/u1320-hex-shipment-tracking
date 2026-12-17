# Use plain grpc-java instead of Micronaut for the gRPC adapter

Status: accepted (generated, pending human review)

## Context

The factory build file is fixed to a single-module Maven project with no annotation-processor setup, while Micronaut's gRPC support relies on its annotation processing and AOT machinery. The acceptance items require a `tracking.Tracking` service with a server-streaming `Track` method and no protoc code generation.

## Decision

Build the adapter with plain grpc-java: a hand-written `MethodDescriptor` (SERVER_STREAMING, full method `tracking.Tracking/Track`) whose request and response marshallers serialize records with Jackson, bound with `ServerCalls.asyncServerStreamingCall` and consumed through `ClientCalls.blockingServerStreamingCall` over the grpc-java in-process transport.

## Consequences

No Micronaut dependency, code generation or annotation processing is needed, so the fixed build file stays untouched and the domain stays framework-free. The cost is that the method descriptors and DTO records are maintained by hand instead of generated from a `.proto` file, and wiring is done manually in the `bootstrap` composition root.
