package com.eduguard.major_guide.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /*
     브라우저는 보안을 위해 실제 데이터를 보내기 전에 OPTIONS라는 메서드로 "이 주소로 요청 보내도 돼?"라고 물어봅니다.
     이를 Preflight 요청이라고 합니다.
     이 설정 클래스는 그 OPTIONS 요청에 대해 **"응, 5173번 리액트라면 환영이야!"**라고 대답해주는 역할을 합니다
     */

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 모든 경로에 대해
                .allowedOrigins("http://localhost:5173") // 리액트 주소 허용
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // OPTIONS 필수!
                .allowedHeaders("*")
                .allowCredentials(false);
    }


}