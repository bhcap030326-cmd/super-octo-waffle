package com.eduguard.major_guide.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration // 이 클래스가 설정 파일임을 스프링에게 알림
public class RestTemplateConfig {

    @Bean // 스프링 컨테이너에 RestTemplate 객체를 등록
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}