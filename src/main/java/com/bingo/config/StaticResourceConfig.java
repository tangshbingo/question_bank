package com.bingo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * 暴露本地上传头像目录。生产环境应将上传目录挂载到持久化存储。
 */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {
    private final AppProperties properties;

    public StaticResourceConfig(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String prefix = properties.upload().publicPrefix().replaceAll("/+$", "");
        Path directory = Path.of(properties.upload().avatarDirectory()).toAbsolutePath().normalize();
        String location = directory.toUri().toString();
        if (!location.endsWith("/")) location += "/";
        registry.addResourceHandler(prefix + "/**").addResourceLocations(location);
    }
}