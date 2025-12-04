package com.jamraft.controller;

import com.jamraft.service.raft.RaftService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class ClaimLeadershipServlet extends HttpServlet {

    private final RaftService raftService = RaftService.getInstance();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");

        try {
            boolean success = raftService.claimLeadership(userId);
            
            if (success) {
                sendJsonSuccess(response, "You are now the leader!");
            } else {
                sendJsonError(response, HttpServletResponse.SC_FORBIDDEN, 
                    "Cannot claim leadership - there is already a leader");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJsonError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Error claiming leadership: " + e.getMessage());
        }
    }

    private void sendJsonSuccess(HttpServletResponse response, String message) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        jakarta.json.JsonObject json = jakarta.json.Json.createObjectBuilder()
                .add("success", true)
                .add("message", message)
                .build();
        
        response.getWriter().print(json.toString());
        response.getWriter().flush();
    }

    private void sendJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        jakarta.json.JsonObject json = jakarta.json.Json.createObjectBuilder()
                .add("success", false)
                .add("error", message)
                .build();
        
        response.getWriter().print(json.toString());
        response.getWriter().flush();
    }
}

