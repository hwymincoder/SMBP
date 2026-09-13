package com.hwymin.core.util;

import com.hwymin.common.util.ClassUtils;
import com.hwymin.common.util.ReflectionUtils;
import com.hwymin.core.constants.RequestLoggingConstants;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Objects;

/**
 * @author Hà Văn Huy
 * @since 28/04/2026
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CoreUtils {
    
    private static final String TENANT_HOLDER = "com.hwymin.multitenant.context.TenantContextHolder";
    private static final String SECURITY_HOLDER = "org.springframework.security.core.context.SecurityContextHolder";
    private static final String SECURITY_UTILS = "com.hwymin.security.util.SecurityUtils";
    
    // Tenant cache
    private static volatile Boolean tenantEnabled;
    private static volatile Class<?> tenantHolderClass;
    private static volatile Method mTenantGetId;
    private static volatile Method mTenantSetId;
    private static volatile Method mTenantClear;
    
    // Security cache
    private static volatile Boolean securityEnabled;
    private static volatile Class<?> securityHolderClass;
    private static volatile Method mSecGetContext;
    private static volatile Method mSecSetContext;
    private static volatile Method mSecClearContext;
    
    // SecurityUtils cache
    private static volatile Class<?> securityUtilsClass;
    private static volatile Method mSecUtilsGetUsername;
    private static volatile Method mSecUtilsGetSubject;
    
    // region Check Availability
    
    /**
     * Checks if multi-tenancy is enabled for the current application.
     *
     * @return true if multi-tenancy is enabled, false otherwise.
     */
    public static boolean isMultiTenantEnabled() {
        ensureTenantCache();
        return Boolean.TRUE.equals(tenantEnabled);
    }
    
    /**
     * Checks if security is enabled for the current application.
     *
     * @return true if security is enabled, false otherwise.
     */
    public static boolean isSecurityEnabled() {
        ensureSecurityCache();
        return Boolean.TRUE.equals(securityEnabled);
    }
    
    // endregion
    
    // region Tenant Helpers
    
    /**
     * Get current tenant id if available.
     */
    public static String getTenantId() {
        if (!isMultiTenantEnabled() || mTenantGetId == null) {
            return null;
        }
        
        try {
            return invokeStaticString(mTenantGetId);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return null;
        }
    }
    
    /**
     * Set current tenant id.
     */
    public static void setTenantId(String tenantId) {
        if (!isMultiTenantEnabled() || tenantId == null || mTenantSetId == null) {
            return;
        }
        
        try {
            mTenantSetId.invoke(null, tenantId);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }
    
    /**
     * Clear tenant context.
     */
    public static void clearTenant() {
        if (!isMultiTenantEnabled() || mTenantClear == null) {
            return;
        }
        try {
            mTenantClear.invoke(null);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }
    
    // endregion
    
    // region Security Helpers
    
    /**
     * Obtain the security context object if available.
     */
    public static Object getSecurityContext() {
        if (!isSecurityEnabled() || mSecGetContext == null) {
            return null;
        }
        try {
            return mSecGetContext.invoke(null);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return null;
        }
    }
    
    /**
     * Replace the security context.
     */
    public static void setSecurityContext(Object context) {
        if (!isSecurityEnabled() || context == null || mSecSetContext == null) {
            return;
        }
        try {
            mSecSetContext.invoke(null, context);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }
    
    /**
     * Clear security context (no-op if unavailable).
     */
    public static void clearSecurityContext() {
        if (!isSecurityEnabled() || mSecClearContext == null) {
            return;
        }
        try {
            mSecClearContext.invoke(null);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }
    
    // endregion
    
    // region Security Utilities
    
    /**
     * Get best-effort username via fis-security SecurityUtils (if present).
     */
    public static String getUsername() {
        ensureSecurityUtilsCache();
        return invokeStaticString(mSecUtilsGetUsername);
    }
    
    /**
     * Get stable subject identifier via fis-security SecurityUtils (if present).
     */
    public static String getSubject() {
        ensureSecurityUtilsCache();
        return invokeStaticString(mSecUtilsGetSubject);
    }
    
    // endregion
    
    // region Request Context
    
    /**
     * Return the current request's correlation/request id.
     */
    public static String getRequestId() {
        return HttpUtils.getAttributeAsString(RequestLoggingConstants.REQUEST_ID_ATTRIBUTE);
    }
    
    /**
     * Return the current request's start time in epoch milliseconds.
     *
     * @return epoch millis of request start, or {@code null} if unavailable
     */
    public static Long getRequestStartTimeMs() {
        String startTimeAttr = RequestLoggingConstants.START_TIME_ATTRIBUTE;
        
        // Try stored as Long
        Long asLong = HttpUtils.getAttribute(startTimeAttr, Long.class);
        if (asLong != null) {
            return asLong;
        }
        
        // Try stored as Instant
        Instant asInstant = HttpUtils.getAttribute(startTimeAttr, Instant.class);
        if (asInstant != null) {
            return asInstant.toEpochMilli();
        }
        
        // Try stored as String (numeric)
        String asString = HttpUtils.getAttributeAsString(startTimeAttr);
        if (asString != null) {
            String s = asString.trim();
            if (!s.isEmpty()) {
                try {
                    return Long.parseLong(s);
                } catch (NumberFormatException ignore) {
                    // fall through
                }
            }
        }
        
        return null;
    }
    
    /**
     * Return the current request's start time as {@link Instant}.
     *
     * @return start time instant, or {@code null} if unavailable
     */
    public static Instant getRequestStartTime() {
        Long ms = getRequestStartTimeMs();
        return ms != null ? Instant.ofEpochMilli(ms) : null;
    }
    
    // endregion
    
    // region Private Methods
    
    private static void ensureTenantCache() {
        if (tenantEnabled != null) {
            return;
        }
        
        synchronized (CoreUtils.class) {
            if (tenantEnabled != null) {
                return;
            }
            
            if (!ClassUtils.exists(TENANT_HOLDER)) {
                tenantEnabled = false;
                return;
            }
            
            try {
                tenantHolderClass = ClassUtils.load(TENANT_HOLDER);
                mTenantGetId = ReflectionUtils.findPublicStatic(tenantHolderClass, "getTenantId", 0);
                mTenantSetId = ReflectionUtils.findPublicStatic(tenantHolderClass, "setTenantId", 1);
                mTenantClear = ReflectionUtils.findPublicStatic(tenantHolderClass, "clear", 0);
                
                ReflectionUtils.makeAccessible(mTenantGetId, mTenantSetId, mTenantClear);
                tenantEnabled = true;
            } catch (Exception ex) {
                tenantEnabled = false;
            }
        }
    }
    
    private static void ensureSecurityCache() {
        if (securityEnabled != null) {
            return;
        }
        
        synchronized (CoreUtils.class) {
            if (securityEnabled != null) {
                return;
            }
            
            if (!ClassUtils.exists(SECURITY_HOLDER)) {
                securityEnabled = false;
                return;
            }
            
            try {
                securityHolderClass = ClassUtils.load(SECURITY_HOLDER);
                
                mSecGetContext = ReflectionUtils.findPublicStatic(securityHolderClass, "getContext", 0);
                mSecSetContext = ReflectionUtils.findPublicStatic(securityHolderClass, "setContext", 1);
                mSecClearContext = ReflectionUtils.findPublicStatic(securityHolderClass, "clearContext", 0);
                
                ReflectionUtils.makeAccessible(mSecGetContext, mSecSetContext, mSecClearContext);
                securityEnabled = true;
            } catch (Exception ex) {
                securityEnabled = false;
            }
        }
    }
    
    private static void ensureSecurityUtilsCache() {
        if (securityUtilsClass != null) {
            return;
        }
        
        synchronized (CoreUtils.class) {
            if (securityUtilsClass != null) {
                return;
            }
            
            if (!ClassUtils.exists(SECURITY_UTILS)) {
                return; // fis-security not on classpath -> keep nulls
            }
            
            try {
                securityUtilsClass = ClassUtils.load(SECURITY_UTILS);
                mSecUtilsGetUsername = ReflectionUtils.findPublicStatic(securityUtilsClass, "getUsername", 0);
                mSecUtilsGetSubject = ReflectionUtils.findPublicStatic(securityUtilsClass, "getSubject", 0);
                ReflectionUtils.makeAccessible(mSecUtilsGetUsername, mSecUtilsGetSubject);
            } catch (Exception ex) {
                securityUtilsClass = null;
                mSecUtilsGetUsername = null;
                mSecUtilsGetSubject = null;
            }
        }
    }
    
    /**
     * Invoke a static no-arg method and return string value.
     */
    private static String invokeStaticString(Method m) {
        if (m == null) {
            return null;
        }
        try {
            Object v = m.invoke(null);
            return Objects.toString(v, null);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
            return null;
        }
    }
    
    // endregion Private Methods
}
