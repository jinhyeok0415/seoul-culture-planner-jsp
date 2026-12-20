package com.seoulgyeol.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 설정 로더. DB 접속 정보와 API 키는 소스에 넣지 않고 db.properties 로 분리한다.
 * 우선순위: JVM 시스템 프로퍼티(-Ddb.url=...) → -Dseoulgyeol.config=경로 의 파일 → 클래스패스의 db.properties
 */
public final class AppConfig {

    private static Properties props;

    private AppConfig() {
    }

    private static synchronized Properties props() {
        if (props == null) {
            Properties p = new Properties();
            String externalPath = System.getProperty("seoulgyeol.config");
            try (InputStream in = externalPath != null
                    ? Files.newInputStream(Path.of(externalPath))
                    : AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        p.load(r);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("설정 파일을 읽지 못했습니다: " + e.getMessage(), e);
            }
            props = p;
        }
        return props;
    }

    /** 키에 해당하는 값. 없으면 null. */
    public static String get(String key) {
        String sys = System.getProperty(key);
        if (sys != null) {
            return sys;
        }
        return props().getProperty(key);
    }

    public static String get(String key, String defaultValue) {
        String v = get(key);
        return v == null || v.isBlank() ? defaultValue : v.trim();
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** db.properties 가 있어 DB 접속 정보를 읽을 수 있는지. */
    public static boolean isDbConfigured() {
        String url = get("db.url");
        String user = get("db.user");
        return url != null && !url.isBlank() && user != null && !user.isBlank()
                && !user.startsWith("YOUR_");
    }

    /** 서울 API 키가 설정되어 있는지 (예시 값 YOUR_... 는 미설정으로 본다). */
    public static boolean hasSeoulApiKey() {
        String k = get("seoul.api.key");
        return k != null && !k.isBlank() && !k.startsWith("YOUR_");
    }
}
