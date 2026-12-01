package com.isix.easyGym.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TurnstileConfig {

    // Turnstile 사이트 키를 설정(turnstile.sitekey)에서 읽어 application 범위에 올려 둔다.
    // 화면(JSP)에서는 ${turnstileSiteKey} 로 꺼내 쓴다. 비밀값(turnstile.secret)은 TurnstileService 가 읽는다.
    @Bean
    public ServletContextInitializer turnstileSiteKeyInitializer(@Value("${turnstile.sitekey:}") String siteKey) {
        return servletContext -> servletContext.setAttribute("turnstileSiteKey", siteKey);
    }
}
