package io.emeraldpay.api

import io.emeraldpay.api.proto.MonitoringGrpc
import io.emeraldpay.api.proto.MonitoringOuterClass
import io.emeraldpay.api.testing.TestService
import io.grpc.Metadata
import io.grpc.ServerCall
import io.grpc.ServerCallHandler
import io.grpc.ServerInterceptor
import io.grpc.ServerInterceptors
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import io.grpc.testing.GrpcCleanupRule
import spock.lang.Specification

class EmeraldCredentialsJwtSpec extends Specification {

    static final Metadata.Key<String> AUTHORIZATION = Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER)

    GrpcCleanupRule grpcCleanup = new GrpcCleanupRule()
    List<String> received = []

    def setup() {
        def capture = new ServerInterceptor() {
            @Override
            <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
                received.add(headers.get(AUTHORIZATION))
                return next.startCall(call, headers)
            }
        }
        grpcCleanup.register(
                InProcessServerBuilder.forName("provided-jwt").directExecutor()
                        .addService(ServerInterceptors.intercept(new TestService(), capture))
                        .build().start()
        )
    }

    def cleanup() {
        grpcCleanup.after()
    }

    def "The server receives the provided JWT as the bearer of each call it is applied to"() {
        setup:
        def channel = grpcCleanup.register(InProcessChannelBuilder.forName("provided-jwt").directExecutor().build())
        def stub = MonitoringGrpc.newBlockingStub(channel)
        def ping = MonitoringOuterClass.PingRequest.newBuilder().build()

        when:
        stub.withInterceptors(EmeraldCredentials.newBuilder().withJwt("jwt-of-user-1").build(channel)).ping(ping)
        stub.withInterceptors(EmeraldCredentials.newBuilder().withJwt("jwt-of-user-2").build(channel)).ping(ping)
        stub.ping(ping)

        then:
        received == ["Bearer jwt-of-user-1", "Bearer jwt-of-user-2", null]
    }

    def "A JWT and a secret token are not used together"() {
        when:
        EmeraldCredentials.newBuilder().withAuthToken("emrld_secret").withJwt("jwt")

        then:
        thrown(IllegalStateException)

        when:
        EmeraldCredentials.newBuilder().withJwt("jwt").withAuthToken("emrld_secret")

        then:
        thrown(IllegalStateException)
    }

    def "An empty JWT is refused"() {
        when:
        EmeraldCredentials.newBuilder().withJwt("").build(null)

        then:
        thrown(IllegalArgumentException)
    }
}
