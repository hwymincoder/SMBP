package com.hwymin.core.exception;

import java.io.Serial;

/**
 * @author Hà Văn Huy
 * @since 26/06/2026
 */
public class BadRequestException extends RuntimeException {
    
    @Serial
    private static final long serialVersionUID = -3884778764998497867L;
    
    public BadRequestException(String message) {
        super(message);
    }
    
    public BadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
