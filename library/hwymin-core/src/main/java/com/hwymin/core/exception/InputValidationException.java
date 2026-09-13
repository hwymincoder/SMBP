package com.hwymin.core.exception;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InputValidationException extends RuntimeException {
    
    @Serial
    private static final long serialVersionUID = -1099485362163686833L;
    
    private final String fieldName;
    private final String errorMessage;
    
    public InputValidationException(String fieldName, String errorMessage) {
        super(String.format("Validation failed for field '%s': %s", fieldName, errorMessage));
        this.fieldName = fieldName;
        this.errorMessage = errorMessage;
    }
}
