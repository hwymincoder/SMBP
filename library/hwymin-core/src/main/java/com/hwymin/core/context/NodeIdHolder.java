package com.hwymin.core.context;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Provides a unique identifier for the current JVM instance (node).
 *
 * @author Hà Văn Huy
 * @since 02/07/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeIdHolder {
    
    /**
     * The unique identifier for this JVM instance.
     * <p>
     * Generated once at class load time and never changes
     * during the application's lifetime.
     * </p>
     */
    private static final String ID = UUID.randomUUID().toString();
    
    /**
     * Returns the unique identifier of this JVM instance.
     *
     * @return the node ID, never {@code null}
     */
    public static String id() {
        return ID;
    }
}
