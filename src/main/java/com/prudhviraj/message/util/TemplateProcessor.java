package com.prudhviraj.message.util;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TemplateProcessor {

    private final ResourceLoader resourceLoader;

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([^:{}]+)(?::([^}]+))?}");

    public TemplateProcessor(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    public String loadAndFillTemplate(String channel, String templateName, Map<String, Object> values) {
        try {
            String path = "classpath:templates/" + channel + "/" + templateName;
            Resource resource = resourceLoader.getResource(path);

            String template = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            return resolvePlaceholders(template, values);
        } catch (Exception e) {
            throw new RuntimeException("❌ Failed to load template: " + channel + "/" + templateName, e);
        }
    }

    private String resolvePlaceholders(String template, Map<String, Object> values) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String key = matcher.group(1);       // variable name
            String defaultVal = matcher.group(2); // default value (optional)

            String replacement = values.getOrDefault(key, defaultVal != null ? defaultVal : "")
                    .toString();

            // Escape $ in replacement to avoid regex issues
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);

        return buffer.toString();
    }
}
