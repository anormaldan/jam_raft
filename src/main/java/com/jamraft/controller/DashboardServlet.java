package com.jamraft.controller;

import com.jamraft.dao.MediaFileDAO;
import com.jamraft.dao.RaftQueueDAO;
import com.jamraft.model.MediaFile;
import com.jamraft.model.QueueEntry;
import com.jamraft.service.raft.RaftService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.List;

public class DashboardServlet extends HttpServlet {

    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();
    private final RaftQueueDAO queueDAO = new RaftQueueDAO();
    private final RaftService raftService = RaftService.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");

        List<MediaFile> userFiles = mediaFileDAO.findByUserId(userId);
        List<MediaFile> allFiles = mediaFileDAO.findAll();
        List<QueueEntry> queue = queueDAO.getQueue();
        Integer leaderId = raftService.getLeaderId();
        boolean isLeader = raftService.isLeader(userId);

        request.setAttribute("userFiles", userFiles);
        request.setAttribute("allFiles", allFiles);
        request.setAttribute("queue", queue);
        request.setAttribute("leaderId", leaderId);
        request.setAttribute("isLeader", isLeader);
        request.setAttribute("clusterSize", raftService.getClusterSize());

        request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);
    }
}
