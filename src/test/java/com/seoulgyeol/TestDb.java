package com.seoulgyeol;

import com.seoulgyeol.config.AppConfig;
import com.seoulgyeol.config.Db;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Assumptions;

/**
 * DAO·서비스 테스트용 DB 준비.
 * 실제 DB(seoulgyeol)를 건드리지 않도록, db.properties 의 접속 URL 에서 DB 이름 뒤에 _test 를 붙인
 * 테스트 전용 DB(seoulgyeol_test)에만 접속하고, sql/schema.sql 로 테이블을 매번 새로 만든다.
 * 테스트 DB 에 연결할 수 없으면 해당 테스트는 건너뛴다(Assumptions).
 */
public final class TestDb {

    private TestDb() {
    }

    /** 테스트 DB 로 접속하도록 시스템 속성을 바꾸고 스키마를 초기화한다. */
    public static void prepare() {
        String url = System.getProperty("test.db.url");
        if (url == null) {
            String base = AppConfig.get("db.url");
            Assumptions.assumeTrue(base != null && !base.isBlank(), "db.properties 가 없어 DB 테스트를 건너뜁니다.");
            url = base.replaceFirst("/seoulgyeol(\\?|$)", "/seoulgyeol_test$1");
        }
        // 안전장치: 이름이 _test 로 끝나는 DB 가 아니면 절대 초기화하지 않는다.
        if (!url.matches(".*/[A-Za-z0-9_]*_test(\\?.*)?$")) {
            throw new IllegalStateException("테스트 DB URL 이 *_test 데이터베이스가 아닙니다: " + url);
        }
        System.setProperty("db.url", url);
        try {
            resetSchema();
        } catch (SQLException | IOException e) {
            Assumptions.abort("테스트 DB(seoulgyeol_test)에 연결할 수 없어 건너뜁니다: " + e.getMessage());
        }
    }

    private static void resetSchema() throws SQLException, IOException {
        Path schema = Path.of("sql", "schema.sql");
        StringBuilder sb = new StringBuilder();
        for (String line : Files.readAllLines(schema, StandardCharsets.UTF_8)) {
            String t = line.trim();
            if (t.startsWith("--") || t.isEmpty()) {
                continue;
            }
            sb.append(line).append('\n');
        }
        try (Connection con = Db.getConnection(); Statement st = con.createStatement()) {
            for (String sql : sb.toString().split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql);
                }
            }
        }
    }
}
