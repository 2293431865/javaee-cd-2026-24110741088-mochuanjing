package com.club.servlet;

import com.club.exception.BizException;
import com.club.model.Activity;
import com.club.model.User;
import com.club.service.ActivityService;
import org.json.JSONObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 活动控制器：活动的新建、编辑、上下架与删除，仅管理员可写操作。
 * 新建 / 编辑 / 上下架走 POST；删除按 RESTful 约定走 DELETE。业务规则见 ActivityService。
 */
@WebServlet("/api/activity")
public class ActivityServlet extends HttpServlet {

    private final ActivityService activityService = new ActivityService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (user == null || !"admin".equals(user.getRole())) {
            ServletUtil.fail(resp, "仅管理员可管理活动", HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        JSONObject body = ServletUtil.readBody(req);
        String action = body.optString("action", "");

        try {
            if ("create".equals(action)) {
                Activity a = new Activity();
                a.setName(body.optString("name", ""));
                a.setDescription(body.optString("description", ""));
                a.setLocation(body.optString("location", ""));
                a.setStartTime(body.optString("startTime", ""));
                a.setEndTime(body.optString("endTime", ""));
                a.setRegistrationDeadline(body.optString("registrationDeadline", ""));
                a.setCapacity(body.optInt("capacity", 50));
                a.setStatus(body.optString("status", "active"));
                a.setOrganizer(body.optString("organizer", ""));
                int id = activityService.create(a);
                JSONObject result = ServletUtil.ok();
                result.put("id", id);
                ServletUtil.write(resp, result);
                return;
            }

            if ("update".equals(action)) {
                int id = body.optInt("id", -1);
                if (id <= 0) {
                    ServletUtil.fail(resp, "参数错误", HttpServletResponse.SC_BAD_REQUEST);
                    return;
                }
                Activity exist = activityService.findById(id);
                if (exist == null) {
                    throw new BizException("活动不存在");
                }
                exist.setName(body.optString("name", exist.getName()));
                exist.setDescription(body.optString("description", exist.getDescription()));
                exist.setLocation(body.optString("location", exist.getLocation()));
                exist.setStartTime(body.optString("startTime", exist.getStartTime()));
                exist.setEndTime(body.optString("endTime", exist.getEndTime()));
                exist.setRegistrationDeadline(body.optString("registrationDeadline", exist.getRegistrationDeadline()));
                exist.setCapacity(body.optInt("capacity", exist.getCapacity()));
                exist.setStatus(body.optString("status", exist.getStatus()));
                exist.setOrganizer(body.optString("organizer", exist.getOrganizer()));
                activityService.update(exist);
                ServletUtil.write(resp, ServletUtil.ok());
                return;
            }

            // 删除活动统一由 doDelete 处理（RESTful），POST 不再接收 delete 动作
            ServletUtil.fail(resp, "未知操作: " + action, HttpServletResponse.SC_BAD_REQUEST);
        } catch (BizException e) {
            ServletUtil.fail(resp, e.getMessage(), HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (user == null || !"admin".equals(user.getRole())) {
            ServletUtil.fail(resp, "仅管理员可管理活动", HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            JSONObject body = ServletUtil.readBody(req);
            int id = body.optInt("id", -1);
            if (id <= 0) {
                // DELETE 也允许从查询参数携带 id，兼容无请求体的调用
                String qid = req.getParameter("id");
                if (qid != null && !qid.trim().isEmpty()) {
                    id = Integer.parseInt(qid.trim());
                }
            }
            if (id <= 0) {
                ServletUtil.fail(resp, "参数错误", HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            activityService.delete(id);
            ServletUtil.write(resp, ServletUtil.ok());
        } catch (NumberFormatException e) {
            ServletUtil.fail(resp, "参数错误", HttpServletResponse.SC_BAD_REQUEST);
        } catch (BizException e) {
            ServletUtil.fail(resp, e.getMessage(), HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("currentUser");
    }
}
