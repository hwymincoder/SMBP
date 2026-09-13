package com.hwymin.core.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Hà Văn Huy
 * @since 14/05/2026
 */
@Hidden
@RestController
public class FaviconController {
    
    @GetMapping("favicon.ico")
    public void favicon() {
        // No-op
    }
}
