package com.hwymin.core.config;

import org.springframework.context.annotation.ComponentScan;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@ComponentScan(basePackages = {
        "com.hwymin.cache",
        "com.hwymin.core",
        "com.hwymin.common",
        "com.hwymin.data",
        "com.hwymin.file",
        "com.hwymin.logging",
        "com.hwymin.messaging",
        "com.hwymin.notification",
        "com.hwymin.security"
})
public class ComponentScanConfig {

}
