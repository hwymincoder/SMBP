package com.hwymin.common.exception;

import java.io.Serial;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
public class CloneFailedException extends RuntimeException {
    
    @Serial
    private static final long serialVersionUID = -585498180921262157L;
    
    public CloneFailedException(String message) {
        super(message);
    }
    
    public CloneFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
