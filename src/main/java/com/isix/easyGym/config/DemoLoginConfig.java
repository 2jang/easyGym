package com.isix.easyGym.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoLoginConfig {

    // 포트폴리오 데모: demo.login.enabled=true 이면 데모 계정을 application 범위의 demoLogin 에 올린다.
    // 로그인 화면(JSP)은 demoLogin 이 있을 때만 안내 문구를 보이고 아이디·비밀번호 칸을 미리 채운다.
    // 가입 화면은 실제 개인정보를 넣지 말라는 안내를 보인다. 설정이 없으면 원래 화면과 같다.
    @Bean
    public ServletContextInitializer demoLoginInitializer(
            @Value("${demo.login.enabled:false}") boolean enabled,
            @Value("${demo.member.id:}") String memberId,
            @Value("${demo.member.password:}") String memberPassword,
            @Value("${demo.operator.id:}") String operatorId,
            @Value("${demo.operator.password:}") String operatorPassword,
            @Value("${demo.admin.id:}") String adminId,
            @Value("${demo.admin.password:}") String adminPassword) {
        return servletContext -> {
            if (!enabled) {
                return;
            }
            Map<String, String> demo = new HashMap<>();
            demo.put("memberId", memberId);
            demo.put("memberPassword", memberPassword);
            demo.put("operatorId", operatorId);
            demo.put("operatorPassword", operatorPassword);
            demo.put("adminId", adminId);
            demo.put("adminPassword", adminPassword);
            servletContext.setAttribute("demoLogin", demo);
        };
    }
}
