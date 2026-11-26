package com.example.BEDACS3.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class PhotoConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:upload}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String resolvedDir = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        if (!resolvedDir.endsWith("/")) {
            resolvedDir = resolvedDir + "/";
        }
        registry.addResourceHandler("/upload/**")
                .addResourceLocations(
                        resolvedDir,
                        "classpath:/static/upload/"
                );
    }
}
