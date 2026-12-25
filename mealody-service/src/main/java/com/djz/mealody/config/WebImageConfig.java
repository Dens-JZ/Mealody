package com.djz.mealody.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地图片目录静态映射（09 §九）：
 * /images/** → mealody.images-dir（默认 ../data/images，即仓库根 data/images）。
 * 开发期由本服务直接出图；生产由 Nginx 出 /images/**。
 */
@Configuration
public class WebImageConfig implements WebMvcConfigurer {

    @Value("${mealody.images-dir:../data/images}")
    private String imagesDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path abs = Paths.get(imagesDir).toAbsolutePath().normalize();
        String location = abs.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/images/**").addResourceLocations(location);
    }
}
