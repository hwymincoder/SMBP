package com.hwymin.common.model;

import com.hwymin.common.enums.SortDirection;
import lombok.Data;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Data
public class SortField {
    
    /**
     * The name of the field to sort by.
     */
    private String field;
    
    /**
     * The direction of the sort (ASC or DESC).
     */
    private SortDirection direction = SortDirection.ASC;
}
