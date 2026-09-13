package com.hwymin.common.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.hwymin.common.constants.DateTimeConstants;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    
    private int status;
    
    private String requestId;
    
    @Builder.Default
    @JsonFormat(pattern = DateTimeConstants.FORMAT_DATE_TIME_SLASH_24H)
    private LocalDateTime timestamp = LocalDateTime.now();
    
    private Long startTime;
    
    private Long endTime;
    
    private Long duration;
    
    private String message;
    
    private String path;
    
    private T data;
    
    private Object error;
}
