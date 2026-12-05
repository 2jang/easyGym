package com.isix.easyGym.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("easyGym API")
                        .version("v1")
                        .description("운동시설 검색과 회원권 결제 사이트 easyGym 의 JSON API 입니다. "
                                + "화면(JSP)을 돌려주는 주소는 빼고, 화면이 fetch·AJAX 로 부르는 주소와 챗봇(SSE)만 담았습니다."))
                // 문서 화면(/docs)이 열린 주소로 요청을 보낸다. 터널 뒤에서는 서버가 스스로 만드는 http 주소가 맞지 않는다.
                .servers(List.of(new Server().url("/").description("이 서버")));
    }
}
