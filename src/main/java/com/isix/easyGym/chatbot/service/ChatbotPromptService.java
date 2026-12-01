package com.isix.easyGym.chatbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 챗봇의 시스템 프롬프트를 만든다.
 *
 * <p>사이트 안내 문장(resources/chatbot/system-prompt.txt)에 업체 목록을 한 줄씩 붙인다.
 * 업체 목록은 DB(detail_tbl)에서 읽어 이름, 종목, 지역, 가격, 대표 운영시간, 무료 서비스만 짧게 줄인다.
 * 검색(RAG) 없이 목록 전체를 프롬프트에 넣는 방식이라, 업체 수가 지금(수백 곳) 정도일 때 맞는 방식이다.
 * 업체가 새로 등록되거나 데모 데이터가 되돌려져도 맞도록 10분마다 다시 만든다.
 */
@Service
public class ChatbotPromptService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotPromptService.class);
    private static final long REFRESH_MILLIS = 10 * 60 * 1000L;

    private static final Pattern HOURS = Pattern.compile("(\\d{1,2}:\\d{2})\\s*[~-]\\s*(\\d{1,2}:\\d{2})");
    private static final Pattern DONG = Pattern.compile("\\(([가-힣0-9]+(?:동|읍|면|가|리))");
    // 이모지가 깨져 저장된 물음표, 이모지 변형 문자 등 글자가 아닌 기호를 지운다.
    private static final Pattern NOISE = Pattern.compile("[?\\uFE0F\\u200D\\p{So}\\p{Cn}]");

    private final JdbcTemplate jdbcTemplate;
    private final String template;

    private volatile String cachedPrompt;
    private volatile long cachedAt;

    public ChatbotPromptService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.template = loadTemplate();
    }

    public String systemPrompt() {
        long now = System.currentTimeMillis();
        String prompt = cachedPrompt;
        if (prompt != null && now - cachedAt < REFRESH_MILLIS) {
            return prompt;
        }
        try {
            List<String> lines = gymLines();
            prompt = template
                    .replace("{{GYM_COUNT}}", String.valueOf(lines.size()))
                    .replace("{{GYM_LIST}}", String.join("\n", lines));
            cachedPrompt = prompt;
            cachedAt = now;
            return prompt;
        } catch (Exception e) {
            // DB 를 읽지 못해도 챗봇은 답하게 한다. 마지막으로 만든 프롬프트가 있으면 그것을 쓴다.
            log.error("챗봇 프롬프트의 업체 목록을 만들지 못했습니다.", e);
            if (cachedPrompt != null) {
                return cachedPrompt;
            }
            return template.replace("{{GYM_COUNT}}", "0").replace("{{GYM_LIST}}", "(업체 목록을 불러오지 못했다)");
        }
    }

    private List<String> gymLines() {
        NumberFormat won = NumberFormat.getIntegerInstance(Locale.KOREA);
        return jdbcTemplate.query(
                "SELECT detailNo, detailBusinessName, detailKoClassification, detailRoadAddress, detailMonthlyPrice, "
                        + "detailDailyTicket, detailFreeService, detailServiceProgram FROM detail_tbl ORDER BY detailNo",
                (rs, i) -> {
                    List<String> cols = new ArrayList<>();
                    cols.add(String.valueOf(rs.getInt("detailNo")));
                    cols.add(clean(rs.getString("detailBusinessName")));
                    cols.add(clean(rs.getString("detailKoClassification")));
                    cols.add(area(rs.getString("detailRoadAddress")));
                    int monthly = rs.getInt("detailMonthlyPrice");
                    cols.add(monthly > 0 ? "월 " + won.format(monthly) + "원" : "-");
                    cols.add(shortText(rs.getString("detailDailyTicket"), 15));
                    cols.add(hours(rs.getString("detailServiceProgram")));
                    cols.add(freeServices(rs.getString("detailFreeService")));
                    return String.join(" | ", cols);
                });
    }

    /** "서울특별시 동작구 상도로 95, 2층 (상도동)" → "서울 동작구 상도동" */
    static String area(String address) {
        if (address == null || address.isBlank()) {
            return "-";
        }
        String[] tokens = address.trim().split("\\s+");
        List<String> parts = new ArrayList<>();
        parts.add(tokens[0].replaceAll("(특별시|광역시|특별자치시|특별자치도|도)$", ""));
        for (int i = 1; i < tokens.length && i <= 2; i++) {
            if (tokens[i].matches(".+(시|군|구)")) {
                parts.add(tokens[i]);
            }
        }
        Matcher dong = DONG.matcher(address);
        if (dong.find()) {
            parts.add(dong.group(1));
        }
        return String.join(" ", parts);
    }

    /** 소개 글에서 대표 운영시간을 하나만 뽑는다. */
    static String hours(String program) {
        if (program == null) {
            return "-";
        }
        if (program.contains("24시간")) {
            return "24시간";
        }
        Matcher m = HOURS.matcher(program);
        return m.find() ? m.group(1) + "~" + m.group(2) : "-";
    }

    /** "수건 / 주차 / 수건 / Wi-fi" → "수건, 주차, Wi-fi" (최대 5개) */
    static String freeServices(String text) {
        if (text == null || text.isBlank()) {
            return "-";
        }
        Set<String> items = new LinkedHashSet<>();
        for (String raw : text.split("[/,·\\n]")) {
            String item = clean(raw);
            if (!item.isEmpty() && item.length() <= 15) {
                items.add(item);
            }
            if (items.size() == 5) {
                break;
            }
        }
        return items.isEmpty() ? "-" : String.join(", ", items);
    }

    static String clean(String text) {
        if (text == null) {
            return "";
        }
        return NOISE.matcher(text).replaceAll(" ").replaceAll("\\s+", " ").trim();
    }

    private static String shortText(String text, int max) {
        String value = clean(text);
        if (value.isEmpty()) {
            return "-";
        }
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private static String loadTemplate() {
        try (InputStream in = new ClassPathResource("chatbot/system-prompt.txt").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("chatbot/system-prompt.txt 를 읽지 못했습니다.", e);
        }
    }
}
