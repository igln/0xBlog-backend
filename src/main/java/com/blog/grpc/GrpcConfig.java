package com.blog.grpc;

import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcConfig {
    // Configuration class for gRPC settings
    // The ApiKeyInterceptor is automatically registered via @GrpcGlobalServerInterceptor
}
