package com.seoulgyeol.controller;

import com.seoulgyeol.model.Plan;
import com.seoulgyeol.model.User;
import com.seoulgyeol.service.PlanService;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/** 내 일정 화면 (AuthFilter 가 로그인한 사용자만 통과시킨다). 수정·삭제는 화면의 JavaScript 가 REST API 로 호출한다. */
@WebServlet(name = "MyPlansServlet", urlPatterns = {"/my/plans"})
public class MyPlansServlet extends HttpServlet {
    private final PlanService planService = new PlanService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = Web.currentUser(req);
        String requested = req.getParameter("status");
        final String tab = Plan.isValidStatus(requested) ? requested : "ALL";
        try {
            List<Plan> all = planService.list(user.getId(), null);
            long planned = all.stream().filter(p -> Plan.PLANNED.equals(p.getStatus())).count();
            req.setAttribute("countAll", all.size());
            req.setAttribute("countPlanned", planned);
            req.setAttribute("countDone", all.size() - planned);
            req.setAttribute("plans", "ALL".equals(tab) ? all : all.stream().filter(p -> p.getStatus().equals(tab)).toList());
        } catch (SQLException e) {
            log("내 일정 조회 실패", e);
            req.setAttribute("loadError", "내 일정을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        req.setAttribute("tab", tab);
        Web.render(req, resp, "my/plans");
    }
}
