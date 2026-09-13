package com.hwymin.common.freemarker;

import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.StringWriter;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * Utility component for rendering FreeMarker templates from dynamic string sources.
 *
 * @author Hà Văn Huy
 * @since 05/08/2026
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FreeMarkerRenderer {
    
    private final Configuration cfg;
    private final StringTemplateLoader loader;
    
    /**
     * Renders a FreeMarker template as plain text.
     * <p>
     * This variant does not enable automatic HTML escaping.
     * </p>
     *
     * @param source the FreeMarker template string (e.g. {@code "Hello ${name}!"})
     * @param model  the data model to be merged into the template
     * @return the rendered output, or the original source if rendering fails
     */
    public String renderText(String source, Map<String, Object> model) {
        return render(source, model, "ftl");
    }
    
    /**
     * Renders a FreeMarker template as HTML.
     * <p>
     * The template is registered with the {@code .ftlh} extension, which activates
     * FreeMarker's built-in HTML escaping behavior.
     * </p>
     *
     * @param source the FreeMarker template string (e.g. {@code "<p>Hello ${name}</p>"})
     * @param model  the data model to be merged into the template
     * @return the rendered output, or the original source if rendering fails
     */
    public String renderHtml(String source, Map<String, Object> model) {
        return render(source, model, "ftlh");
    }
    
    // region Internals
    
    private String render(String source, Map<String, Object> model, String ext) {
        if (source == null || source.isBlank()) {
            return source;
        }
        String name = nameByContent(source, ext);
        loader.putTemplate(name, source);
        try (StringWriter out = new StringWriter()) {
            Template t = cfg.getTemplate(name);
            t.process(model == null ? Map.of() : model, out);
            return out.toString();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return source;
        }
    }
    
    private String nameByContent(String content, String ext) {
        CRC32 crc = new CRC32();
        crc.update(content.getBytes());
        return "dyn/" + Long.toHexString(crc.getValue()) + "." + ext;
    }
    
    // endregion
}
