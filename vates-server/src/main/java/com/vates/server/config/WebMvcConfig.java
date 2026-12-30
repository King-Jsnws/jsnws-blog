package com.vates.server.config;

import com.vates.server.common.AuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

/**
 * Web 配置：CORS（前端 8080 直连 8081）、鉴权拦截器、上传文件静态映射
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${vates.upload-base-dir}")
    private String uploadBaseDir;

    /** 音乐文件目录（线上由 nginx 暴露 /media/music/，后端也做同路径映射便于本地访问） */
    @Value("${vates.media-music-dir:./media/music}")
    private String mediaMusicDir;

    public WebMvcConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    /**
     * 用 Filter 处理 CORS：预检请求（OPTIONS）不会携带 Authorization，
     * 必须在到达鉴权拦截器之前就返回跨域响应头，否则 /admin/** 会被拦截成 code=300
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(Collections.singletonList("*"));
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(Collections.singletonList("*"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /resource/upload 落盘在 uploadBaseDir/{key}，key 形如 articlePicture/xxx.png
        File base = new File(uploadBaseDir);
        if (!base.exists()) {
            base.mkdirs();
        }
        String location = "file:" + base.getAbsolutePath().replace("\\", "/") + "/";
        registry.addResourceHandler("/resource/file/**").addResourceLocations(location);

        // 音乐目录：与 nginx 的 /media/music/ 保持一致，后端直接托管时也能播放/预览
        File musicBase = new File(mediaMusicDir);
        if (!musicBase.exists()) {
            musicBase.mkdirs();
        }
        String musicLocation = "file:" + musicBase.getAbsolutePath().replace("\\", "/") + "/";
        registry.addResourceHandler("/media/music/**").addResourceLocations(musicLocation);
    }
}
