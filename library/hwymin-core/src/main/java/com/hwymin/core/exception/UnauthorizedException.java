package com.hwymin.core.exception;

import java.io.Serial;

/**
 * @author Hà Văn Huy
 * @since 26/06/2026
 */
public class UnauthorizedException extends RuntimeException {
    
    @Serial
    private static final long serialVersionUID = 1373447245453306719L;
    
    public UnauthorizedException(String message) {
        super(message);
    }
    
    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause);
    }
}
