package com.ccm.common.config;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * SPA 라우팅 (ARCHITECTURE 1절). {@code /api/**}와 정적 파일(확장자 있는 경로) 이외의 GET 요청은
 * {@code index.html}로 응답해 새로고침 시 404를 막는다. 프론트 빌드 결과는 {@code classpath:/static/}에 있다.
 * 없는 {@code /api/**}·정적 파일은 index.html이 아니라 404다.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    static final String STATIC_LOCATION = "classpath:/static/";
    static final String INDEX = "index.html";

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/" + INDEX);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC_LOCATION)
                .resourceChain(true)
                .addResolver(new SpaFallbackResolver());
    }

    static class SpaFallbackResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource requested = location.createRelative(resourcePath);
            if (requested.exists() && requested.isReadable()) {
                return requested;
            }
            if (isApiPath(resourcePath) || hasExtension(resourcePath)) {
                return null;
            }
            Resource index = new ClassPathResource("static/" + INDEX);
            return index.exists() ? index : null;
        }

        private static boolean isApiPath(String path) {
            return path.equals("api") || path.startsWith("api/");
        }

        private static boolean hasExtension(String path) {
            return path.substring(path.lastIndexOf('/') + 1).contains(".");
        }
    }
}
