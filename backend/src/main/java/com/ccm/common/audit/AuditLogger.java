package com.ccm.common.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.stereotype.Component;

/**
 * 업무(감사) 로그 (ARCHITECTURE 8.2). 형식: {@code [AUDIT] EVENT key=value key=value ...}.
 *
 * <p>키·값은 쌍으로 넘긴다: {@code audit.info("LOGIN_SUCCESS", "loginId", id, "ip", ip)}. 값이 비어 있거나
 * 공백·따옴표·등호를 포함하면 큰따옴표로 감싸고, 줄바꿈 등 제어 문자는 공백으로 바꿔 한 줄을 유지한다.
 * 비밀번호·해시·세션 ID·CSRF 토큰은 값으로 넘기지 않는다(8.4).
 */
@Component
public class AuditLogger {

    public static final String PREFIX = "[AUDIT]";

    private static final Logger log = LoggerFactory.getLogger("AUDIT");

    public void info(String event, Object... keyValues) {
        write(Level.INFO, event, keyValues);
    }

    public void warn(String event, Object... keyValues) {
        write(Level.WARN, event, keyValues);
    }

    public void error(String event, Object... keyValues) {
        write(Level.ERROR, event, keyValues);
    }

    private void write(Level level, String event, Object[] keyValues) {
        String line = format(event, keyValues);
        switch (level) {
            case ERROR -> log.error(line);
            case WARN -> log.warn(line);
            default -> log.info(line);
        }
    }

    /** 로그 한 줄 본문을 만든다. */
    static String format(String event, Object... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("감사 로그 키·값은 쌍으로 지정해야 합니다.");
        }
        StringBuilder sb = new StringBuilder(PREFIX).append(' ').append(event);
        for (int i = 0; i < keyValues.length; i += 2) {
            sb.append(' ').append(keyValues[i]).append('=').append(formatValue(keyValues[i + 1]));
        }
        return sb.toString();
    }

    private static String formatValue(Object value) {
        if (value == null) {
            return "-";
        }
        StringBuilder cleaned = new StringBuilder();
        value.toString().codePoints().forEach(cp -> cleaned.appendCodePoint(Character.isISOControl(cp) ? ' ' : cp));
        String text = cleaned.toString();
        boolean needQuote = text.isEmpty() || text.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '=');
        if (!needQuote) {
            return text;
        }
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
