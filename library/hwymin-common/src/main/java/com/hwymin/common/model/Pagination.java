package com.hwymin.common.model;

import lombok.Data;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Data
public class Pagination {
    
    /**
     * The page number for pagination (0-based index).
     */
    private int page = 0;
    
    /**
     * The size of each page for pagination.
     */
    private int size = 10;
}
