package com.hwymin.common.model.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hwymin.common.model.Pagination;
import com.hwymin.common.model.SortField;
import lombok.Data;

import java.util.List;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SearchRequest<T> {
    
    /**
     * The data to search for (generic type).
     */
    private T filter;
    
    /**
     * Pagination information.
     */
    private Pagination pagination;
    
    /**
     * The list of fields to sort by, along with their sort direction.
     */
    private List<SortField> sorts;
}
