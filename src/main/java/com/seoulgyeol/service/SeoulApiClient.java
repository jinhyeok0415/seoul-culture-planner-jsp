package com.seoulgyeol.service;

import com.seoulgyeol.config.AppConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 서울 열린데이터광장 문화행사 API 호출 (외부 Open API 요청).
 * 요청 URL: http://openapi.seoul.go.kr:8088/{인증키}/json/culturalEventInfo/{시작}/{끝}/
 */
public class SeoulApiClient implements PageFetcher {
    private static final String BASE = "http://openapi.seoul.go.kr:8088/%s/json/culturalEventInfo/%d/%d/";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /** 페이지 한 번에 가져오는 건수 (API 최대 1,000) */
    public static final int PAGE_SIZE = 1000;

    private final String apiKey;

    public SeoulApiClient() {
        this(AppConfig.get("seoul.api.key"));
    }

    public SeoulApiClient(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String fetch(int start, int end) throws SeoulApiException {
        if (apiKey == null || apiKey.isBlank() || apiKey.startsWith("YOUR_")) {
            throw new SeoulApiException("서울 API 인증키가 설정되지 않았습니다. db.properties 의 seoul.api.key 를 확인하세요.");
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(String.format(BASE, apiKey, start, end)))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new SeoulApiException("서울 API 호출 실패 (HTTP " + response.statusCode() + ")");
            }
            return response.body();
        } catch (IOException e) {
            throw new SeoulApiException("서울 API 에 연결하지 못했습니다. 네트워크를 확인하세요.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SeoulApiException("서울 API 호출이 중단되었습니다.", e);
        }
    }
}
