package com.bookit.Api.config;

import java.util.concurrent.TimeUnit;

import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartResolver;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.MultipartConfigElement;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/resources/**")
                .addResourceLocations("file:./static/uploads/")
                .setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS));
    }

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        // Set file size limit to 500MB
        factory.setMaxFileSize(DataSize.ofMegabytes(500));
        // Set total request size to 500MB
        factory.setMaxRequestSize(DataSize.ofMegabytes(500));
        // Set threshold for writing to disk
        factory.setFileSizeThreshold(DataSize.ofMegabytes(2));
        return factory.createMultipartConfig();
    }

    @Bean
    public MultipartResolver multipartResolver() {
        return new StandardServletMultipartResolver();
    }
}