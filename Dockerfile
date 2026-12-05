# easyGym 실행 이미지 (Spring Boot 3 + JSP, 화면과 서버가 한 앱)
#
# JSP 는 실행 가능한 jar 안에서는 동작하지 않는다. 그래서 bootWar 로 WAR 을 만든다.
# WAR 은 묶인 채로(java -jar)도 실행되지만, 여기서는 풀어 놓은 폴더(/app)에서 실행한다.
#   - 정적 이미지(780MB)를 WAR 에 다시 압축해 넣지 않고 따로 복사한다.
#     코드만 고쳐 다시 빌드할 때 이 큰 층을 새로 만들지 않는다.
#   - 첨부 파일 내려받기(/nodownload 등)는 WAR 안이 아니라 디스크의 파일을 읽는다.

# ---- 1단계: Gradle 로 bootWar 만들기 ----
FROM gradle:8.8-jdk17 AS build
WORKDIR /work
COPY settings.gradle build.gradle ./
COPY src/main/java src/main/java
COPY src/main/webapp src/main/webapp
# resources 중 설정, MyBatis 매퍼, 챗봇 프롬프트, API 문서 화면만 넣는다. static(이미지)은 2단계에서 바로 복사한다.
COPY src/main/resources/application.properties src/main/resources/mybatis-config.xml src/main/resources/
COPY src/main/resources/mybatis src/main/resources/mybatis
# 챗봇의 시스템 프롬프트(사이트 안내 문장)
COPY src/main/resources/chatbot src/main/resources/chatbot
# API 문서 화면(/docs 의 Scalar)
COPY src/main/resources/docs src/main/resources/docs
RUN --mount=type=cache,target=/home/gradle/.gradle/caches \
    gradle --no-daemon bootWar
RUN mkdir /exploded && cd /exploded && jar -xf /work/build/libs/*.war

# ---- 2단계: 실행 (JRE 17) ----
FROM eclipse-temurin:17-jre
WORKDIR /app
# 잘 바뀌지 않는 큰 파일을 먼저 넣어, 코드만 고쳤을 때는 이 층을 다시 만들지 않게 한다.
COPY src/main/resources/static/ WEB-INF/classes/static/
COPY --from=build /exploded/ ./
# 첨부 파일 내려받기(/frdownload, /nodownload)는 작업 폴더 기준 src/main/resources/static/images/... 를 읽는다.
# 개발할 때와 같은 경로로 찾을 수 있게 링크를 걸어 둔다.
RUN mkdir -p src/main/resources \
 && ln -s /app/WEB-INF/classes/static src/main/resources/static \
 && useradd --uid 10001 --no-create-home --shell /usr/sbin/nologin app
USER app
EXPOSE 8090
ENTRYPOINT ["java", "-cp", "/app", "org.springframework.boot.loader.launch.WarLauncher"]
