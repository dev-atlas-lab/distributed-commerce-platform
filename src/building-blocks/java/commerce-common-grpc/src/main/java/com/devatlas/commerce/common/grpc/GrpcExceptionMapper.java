package com.devatlas.commerce.common.grpc;

import com.devatlas.commerce.common.error.ConflictException;
import com.devatlas.commerce.common.error.DomainException;
import com.devatlas.commerce.common.error.InfrastructureException;
import com.devatlas.commerce.common.error.NotFoundException;
import com.devatlas.commerce.common.error.ValidationException;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.Objects;

/**
 * Bidirectional gRPC metadata and exception mapping aligned with ADR-0012 and ADR-0013.
 */
public final class GrpcExceptionMapper {

    public static final Metadata.Key<String> CORRELATION_ID_KEY =
            Metadata.Key.of("x-correlation-id", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> AUTHORIZATION_KEY =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> ERROR_CODE_KEY =
            Metadata.Key.of("x-error-code", Metadata.ASCII_STRING_MARSHALLER);

    public static final Duration DEFAULT_DEADLINE = Duration.ofSeconds(3);
    private static final String DEFAULT_INFRA_DETAIL = "An infrastructure error occurred while processing the RPC.";

    private GrpcExceptionMapper() {
    }

    public static StatusRuntimeException toStatusRuntimeException(Throwable throwable, String correlationId) {
        Objects.requireNonNull(throwable, "throwable must not be null");

        Status status;
        String errorCode;
        switch (throwable) {
            case ValidationException valEx -> {
                status = Status.INVALID_ARGUMENT.withDescription(valEx.getMessage());
                errorCode = valEx.getErrorCode();
            }
            case NotFoundException notFoundEx -> {
                status = Status.NOT_FOUND.withDescription(notFoundEx.getMessage());
                errorCode = notFoundEx.getErrorCode();
            }
            case ConflictException conflictEx -> {
                status = Status.ABORTED.withDescription(conflictEx.getMessage());
                errorCode = conflictEx.getErrorCode();
            }
            case DomainException domainEx -> {
                status = Status.FAILED_PRECONDITION.withDescription(domainEx.getMessage());
                errorCode = domainEx.getErrorCode();
            }
            case InfrastructureException infraEx -> {
                status = Status.UNAVAILABLE.withDescription(DEFAULT_INFRA_DETAIL);
                errorCode = infraEx.getErrorCode();
            }
            case IllegalArgumentException argEx -> {
                status = Status.INVALID_ARGUMENT.withDescription(argEx.getMessage());
                errorCode = "INVALID_ARGUMENT";
            }
            default -> {
                status = Status.INTERNAL.withDescription("An unexpected internal RPC error occurred.");
                errorCode = "INTERNAL_SERVER_ERROR";
            }
        }

        Metadata trailers = new Metadata();
        trailers.put(ERROR_CODE_KEY, errorCode);
        if (correlationId != null && !correlationId.isBlank()) {
            trailers.put(CORRELATION_ID_KEY, correlationId);
        }
        return status.asRuntimeException(trailers);
    }
}
