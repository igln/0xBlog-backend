package com.blog.grpc;

import io.grpc.*;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.springframework.beans.factory.annotation.Value;

import java.util.Set;

@GrpcGlobalServerInterceptor
public class ApiKeyInterceptor implements ServerInterceptor {

    private static final Metadata.Key<String> API_KEY_HEADER =
            Metadata.Key.of("x-api-key", Metadata.ASCII_STRING_MARSHALLER);

    private static final Set<String> PROTECTED_METHODS = Set.of(
            "CreatePost",
            "DeletePost",
            "ModerateComment",
            "DeleteComment"
    );

    @Value("${blog.api-key}")
    private String validApiKey;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        String methodName = call.getMethodDescriptor().getBareMethodName();

        if (PROTECTED_METHODS.contains(methodName)) {
            String apiKey = headers.get(API_KEY_HEADER);

            if (apiKey == null || apiKey.isBlank()) {
                call.close(Status.UNAUTHENTICATED.withDescription("API key is required"), new Metadata());
                return new ServerCall.Listener<>() {};
            }

            if (!validApiKey.equals(apiKey)) {
                call.close(Status.UNAUTHENTICATED.withDescription("Invalid API key"), new Metadata());
                return new ServerCall.Listener<>() {};
            }
        }

        return next.startCall(call, headers);
    }
}
