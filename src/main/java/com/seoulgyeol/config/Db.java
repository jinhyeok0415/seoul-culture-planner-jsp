package com.seoulgyeol.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC 연결 팩토리. 호출한 쪽에서 try-with-resources 로 반드시 닫는다.
 * 접속 URL 에는 한글이 깨지지 않도록 useUnicode / characterEncoding=UTF-8 옵션이 들어 있다. (db.properties)
 */
public final class Db {

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("MySQL 드라이버(mysql-connector-j)를 찾을 수 없습니다.");
        }
    }

    private Db() {
    }

    public static Connection getConnection() throws SQLException {
        if (!AppConfig.isDbConfigured()) {
            throw new SQLException("DB 설정이 없습니다. src/main/resources/db.properties.example 을 db.properties 로 복사해 값을 채우세요.");
        }
        return DriverManager.getConnection(
                AppConfig.get("db.url"),
                AppConfig.get("db.user"),
                AppConfig.get("db.password", ""));
    }
}
