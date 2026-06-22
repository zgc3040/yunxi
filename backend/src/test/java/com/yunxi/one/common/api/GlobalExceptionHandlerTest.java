package com.yunxi.one.common.api;

import com.yunxi.one.admin.log.SystemErrorLogService;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(mock(SystemErrorLogService.class));

    @Test
    void unsupportedMethodReturnsDedicatedClientError() {
        ApiResponse<Void> response = handler.handleMethodNotSupported();

        assertThat(response.getCode()).isEqualTo(40500);
        assertThat(response.getMessage()).isEqualTo("请求方法不支持");
    }

    @Test
    void missingParameterIsNotReportedAsSystemError() {
        ApiResponse<Void> response = handler.handleMissingRequestParameter(
                new MissingServletRequestParameterException("enabled", "boolean"));

        assertThat(response.getCode()).isEqualTo(40000);
        assertThat(response.getMessage()).contains("enabled");
    }

    @Test
    void invalidParameterTypeIsNotReportedAsSystemError() {
        MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
                "not-a-boolean", Boolean.class, "enabled", null, null);

        ApiResponse<Void> response = handler.handleArgumentTypeMismatch(exception);

        assertThat(response.getCode()).isEqualTo(40000);
        assertThat(response.getMessage()).contains("enabled");
    }
}
