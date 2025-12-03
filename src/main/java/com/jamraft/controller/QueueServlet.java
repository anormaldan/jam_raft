package com.jamraft.controller;

import com.jamraft.service.raft.RaftService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;

public class QueueServlet extends HttpServlet {

    private final RaftService raftService = RaftService.getInstance();
    private final com.jamraft.dao.RaftQueueDAO queueDAO = new com.jamraft.dao.RaftQueueDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        java.util.List<com.jamraft.model.QueueEntry> queue = queueDAO.getQueue();
        jakarta.json.JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();

        for (com.jamraft.model.QueueEntry entry : queue) {
            arrayBuilder.add(Json.createObjectBuilder()
                    .add("logIndex", entry.getLogIndex())
                    .add("fileId", entry.getFileId())
                    .add("leaderId", entry.getLeaderId())
                    .add("status", entry.getStatus())
                    .add("filename", entry.getFilename() != null ? entry.getFilename() : "Unknown"));
        }

        JsonObject json = Json.createObjectBuilder()
                .add("success", true)
                .add("queue", arrayBuilder)
                .build();

        PrintWriter out = response.getWriter();
        out.print(json.toString());
        out.flush();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null) {
            sendJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Action required");
            return;
        }

        try {
            boolean success = false;
            String message = "";

            switch (pathInfo) {
                case "/add":
                    String fileIdParam = request.getParameter("fileId");
                    if (fileIdParam != null) {
                        int fileId = Integer.parseInt(fileIdParam);
                        success = raftService.addToQueue(userId, fileId);
                        message = success ? "File added to queue" : "Only leader can add to queue";
                    } else {
                        sendJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "File ID required");
                        return;
                    }
                    break;

                case "/play":
                    success = raftService.playQueue(userId);
                    message = success ? "Playback started" : "Only leader can control playback";
                    break;

                case "/pause":
                    success = raftService.pauseQueue(userId);
                    message = success ? "Playback paused" : "Only leader can control playback";
                    break;

                case "/remove":
                    String entryIdParam = request.getParameter("entryId");
                    if (entryIdParam != null) {
                        int entryId = Integer.parseInt(entryIdParam);
                        success = raftService.removeFromQueue(userId, entryId);
                        message = success ? "Item removed from queue" : "Only leader can remove from queue";
                    } else {
                        sendJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Entry ID required");
                        return;
                    }
                    break;

                case "/finish":
                    success = raftService.finishPlayback(userId);
                    message = success ? "Playback finished" : "Only leader can finish playback";
                    break;

                default:
                    sendJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid action");
                    return;
            }

            if (success) {
                sendJsonSuccess(response, message);
            } else {
                sendJsonError(response, HttpServletResponse.SC_FORBIDDEN, message);
            }
        } catch (NumberFormatException e) {
            sendJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid file ID");
        } catch (Throwable e) {
            e.printStackTrace();

            // Log to file
            try {
                String logPath = getServletContext().getRealPath("/") + "error_log.txt";
                java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(logPath, true));
                pw.println("Error at " + new java.util.Date());
                e.printStackTrace(pw);
                pw.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }

            java.io.StringWriter sw = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(sw));
            sendJsonError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Server error: " + e.getMessage() + " | Stack: " + sw.toString());
        }
    }

    private void sendJsonSuccess(HttpServletResponse response, String message) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JsonObject json = Json.createObjectBuilder()
                .add("success", true)
                .add("message", message)
                .build();
        PrintWriter out = response.getWriter();
        out.print(json.toString());
        out.flush();
    }

    private void sendJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JsonObject json = Json.createObjectBuilder()
                .add("success", false)
                .add("error", message)
                .build();
        PrintWriter out = response.getWriter();
        out.print(json.toString());
        out.flush();
    }
}
