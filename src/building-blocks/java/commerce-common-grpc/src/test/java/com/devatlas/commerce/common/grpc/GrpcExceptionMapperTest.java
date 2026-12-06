package com.devatlas.commerce.common.grpc;

import static org.assertj.core.api.Assertions.assertThat;

import com.devatlas.commerce.common.error.ErrorCode;
import com.devatlas.commerce.common.error.NotFoundException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

class GrpcExceptionMapperTest {

    @Test
    void shouldMapNotFoundExceptionWithMetadataTrailers() {
        StatusRuntimeException ex = GrpcExceptionMapper.toStatusRuntimeException(
                new NotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product missing"),
                "corr-123");

        assertThat(ex.getStatus().getCode()).isEqualTo(Status.Code.NOT_FOUND);
        assertThat(ex.getTrailers().get(GrpcExceptionMapper.ERROR_CODE_KEY)).isEqualTo("PRODUCT_NOT_FOUND");
        assertThat(ex.getTrailers().get(GrpcExceptionMapper.CORRELATION_ID_KEY)).isEqualTo("corr-123");
    }
}
