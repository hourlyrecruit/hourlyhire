package com.hourlyhire.ai.exception;

import com.hourlyhire.shared.enums.ErrorCode;
import com.hourlyhire.shared.exception.BusinessException;

public class AiProviderException extends BusinessException {

    public AiProviderException(String message) {
        super(ErrorCode.AI_PROVIDER_ERROR, message);
    }

    public AiProviderException(
            ErrorCode errorCode,
            String message
    ) {
        super(errorCode, message);
    }

    public AiProviderException(
            ErrorCode errorCode,
            String message,
            Throwable cause
    ) {
        super(errorCode, message, cause);
    }
}
