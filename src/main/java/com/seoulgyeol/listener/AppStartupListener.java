package com.seoulgyeol.listener;

import com.seoulgyeol.config.AppConfig;
import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.service.EventCollectorService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * 서버 시작 시 점검: DB 설정이 없으면 안내를 로그에 남기고, events 테이블이 비어 있고 API 키가 있으면
 * 백그라운드로 첫 수집을 실행한다. (서버 기동을 막지 않도록 별도 스레드)
 */
@WebListener
public class AppStartupListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        if (!AppConfig.isDbConfigured()) {
            sce.getServletContext().log("[서울결] DB 설정이 없습니다. src/main/resources/db.properties.example 을 db.properties 로 복사해 값을 채우세요.");
            return;
        }
        Thread t = new Thread(() -> {
            try {
                if (new EventDao().count() == 0 && AppConfig.hasSeoulApiKey()) {
                    sce.getServletContext().log("[서울결] 저장된 행사가 없어 서울 API 에서 첫 수집을 시작합니다.");
                    sce.getServletContext().log("[서울결] " + new EventCollectorService().collect(true).message);
                }
            } catch (Exception e) {
                sce.getServletContext().log("[서울결] 시작 시 수집을 건너뜁니다: " + e.getMessage());
            }
        }, "seoulgyeol-initial-sync");
        t.setDaemon(true);
        t.start();
    }
}
