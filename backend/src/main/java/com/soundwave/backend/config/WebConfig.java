package com.soundwave.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Раздача загруженных файлов из каталога app.upload.dir и локальных обложек. */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final UploadProperties uploadProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(uploadProperties.getDir()).toAbsolutePath().normalize();
        registry.addResourceHandler(uploadProperties.getPublicPath() + "/**")
                .addResourceLocations("file:" + root + File.separator)
                .setCachePeriod(3600);
        // Локальные SVG-обложки альбомов из сида (classpath:/static/covers)
        registry.addResourceHandler("/covers/**")
                .addResourceLocations("classpath:/static/covers/")
                .setCachePeriod(3600);
    }
}