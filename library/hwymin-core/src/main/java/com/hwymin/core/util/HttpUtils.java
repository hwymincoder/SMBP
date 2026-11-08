package com.hwymin.core.util;

import com.hwymin.common.util.ObjectUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.lang.Nullable;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class HttpUtils {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    public static boolean isBodySupported(HttpMethod method) {
        if (method == null) {
            return false;
        }

        return method == HttpMethod.POST
                || method == HttpMethod.PUT
                || method == HttpMethod.PATCH
                || method == HttpMethod.DELETE;
    }

    public static boolean isMultipart(HttpHeaders headers) {
        if (headers == null) {
            return false;
        }

        MediaType contentType = headers.getContentType();

        return contentType != null && MediaType.MULTIPART_FORM_DATA.includes(contentType);
    }

    public static boolean shouldLogRequestBody(HttpMethod method, HttpHeaders headers) {
        return isBodySupported(method) && !isMultipart(headers);
    }

    public static boolean isBinaryOrMediaResponse(HttpHeaders httpHeaders) {
        if (httpHeaders == null || !httpHeaders.containsHeader(HttpHeaders.CONTENT_TYPE)) {
            return false;
        }

        String contentType = httpHeaders.getFirst(HttpHeaders.CONTENT_TYPE);
        if (contentType == null) {
            return false;
        }

        contentType = contentType.toLowerCase();
        return contentType.startsWith(MediaType.APPLICATION_OCTET_STREAM_VALUE)
                || contentType.startsWith("image/")
                || contentType.startsWith("video/")
                || contentType.startsWith(MediaType.APPLICATION_PDF_VALUE)
                || contentType.startsWith("application/vnd.")
                || contentType.startsWith("application/msword")
                || contentType.startsWith("application/x-");
    }

    public static boolean isPathExcluded(String path, List<String> excludeUrls) {
        if (excludeUrls == null || excludeUrls.isEmpty()) {
            return false;
        }

        return excludeUrls.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    public static HttpHeaders withNegotiation(@Nullable HttpHeaders headers,
                                              @Nullable MediaType contentType,
                                              @Nullable List<MediaType> accept) {
        HttpHeaders h = (headers == null ? new HttpHeaders() : headers);
        if (contentType != null && !h.containsHeader(HttpHeaders.CONTENT_TYPE)) {
            h.setContentType(contentType);
        }
        if (accept != null && !accept.isEmpty() && !h.containsHeader(HttpHeaders.ACCEPT)) {
            h.setAccept(accept);
        }
        return h;
    }

    public static HttpHeaders contentTypeIfMissing(@Nullable HttpHeaders headers, MediaType contentType) {
        HttpHeaders h = (headers == null ? new HttpHeaders() : headers);
        if (!h.containsHeader(HttpHeaders.CONTENT_TYPE)) {
            h.setContentType(contentType);
        }
        return h;
    }

    public static HttpHeaders acceptIfMissing(@Nullable HttpHeaders headers, MediaType... accept) {
        HttpHeaders h = (headers == null ? new HttpHeaders() : headers);
        if (accept != null && accept.length > 0 && !h.containsHeader(HttpHeaders.ACCEPT)) {
            h.setAccept(List.of(accept));
        }
        return h;
    }

    public static HttpHeaders withJson(@Nullable HttpHeaders headers) {
        return withNegotiation(headers, MediaType.APPLICATION_JSON, List.of(MediaType.APPLICATION_JSON));
    }

    public static HttpHeaders withXml(@Nullable HttpHeaders headers) {
        MediaType xml = MediaType.APPLICATION_XML;
        return withNegotiation(headers, xml, List.of(xml));
    }

    public static HttpHeaders withSoap11(@Nullable HttpHeaders headers) {
        return withNegotiation(headers, MediaType.TEXT_XML, List.of(MediaType.APPLICATION_XML, MediaType.TEXT_XML));
    }

    public static HttpHeaders withSoap12(@Nullable HttpHeaders headers) {
        MediaType soap12 = MediaType.parseMediaType("application/soap+xml");
        return withNegotiation(headers, soap12, List.of(MediaType.APPLICATION_XML, soap12));
    }

    public static HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    public static Object getAttribute(HttpServletRequest request, String name) {
        if (request == null || name == null) {
            return null;
        }
        return request.getAttribute(name);
    }

    public static <T> T getAttribute(HttpServletRequest request, String name, Class<T> type) {
        if (request == null || name == null || type == null) {
            return null;
        }
        Object value = request.getAttribute(name);
        return ObjectUtils.safeCast(value, type);
    }

    public static <T> T getAttributeOrDefault(HttpServletRequest request,
                                              String name,
                                              Class<T> type,
                                              T defaultValue) {
        T value = getAttribute(request, name, type);
        return value != null ? value : defaultValue;
    }

    public static String getAttributeAsString(HttpServletRequest request, String name) {
        return getAttribute(request, name, String.class);
    }

    public static void setAttribute(HttpServletRequest request, String name, Object value) {
        if (request == null || name == null) {
            return;
        }
        if (value == null) {
            request.removeAttribute(name);
        } else {
            request.setAttribute(name, value);
        }
    }

    public static void removeAttribute(HttpServletRequest request, String name) {
        if (request == null || name == null) {
            return;
        }
        request.removeAttribute(name);
    }

    public static Object getAttribute(String name) {
        return getAttribute(currentRequest(), name);
    }

    public static <T> T getAttribute(String name, Class<T> type) {
        return getAttribute(currentRequest(), name, type);
    }

    public static <T> T getAttributeOrDefault(String name, Class<T> type, T defaultValue) {
        return getAttributeOrDefault(currentRequest(), name, type, defaultValue);
    }

    public static String getAttributeAsString(String name) {
        return getAttributeAsString(currentRequest(), name);
    }

    public static void setAttribute(String name, Object value) {
        setAttribute(currentRequest(), name, value);
    }

    public static void removeAttribute(String name) {
        removeAttribute(currentRequest(), name);
    }

    public static Map<String, List<String>> getParameterListMap(HttpServletRequest request) {
        if (request == null) {
            return Map.of();
        }
        Map<String, String[]> raw = request.getParameterMap();
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> entry : raw.entrySet()) {
            String[] values = entry.getValue();
            List<String> list = (values != null ? List.of(values) : List.of());
            result.put(entry.getKey(), list);
        }
        return Collections.unmodifiableMap(result);
    }

    public static Map<String, List<String>> getParameterListMap() {
        return getParameterListMap(currentRequest());
    }

    public static Map<String, String> getFirstParameterMap(HttpServletRequest request) {
        Map<String, List<String>> listMap = getParameterListMap(request);
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : listMap.entrySet()) {
            List<String> values = entry.getValue();
            result.put(entry.getKey(), (values != null && !values.isEmpty()) ? values.get(0) : null);
        }
        return Collections.unmodifiableMap(result);
    }

    public static Map<String, String> getFirstParameterMap() {
        return getFirstParameterMap(currentRequest());
    }

}
