package com.jamraft.controller;

import com.jamraft.dao.RaftQueueDAO;
import com.jamraft.dao.MediaFileDAO;
import com.jamraft.model.QueueEntry;
import com.jamraft.model.MediaFile;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class QueueAPIServlet extends HttpServlet {

    private final RaftQueueDAO queueDAO = new RaftQueueDAO();
    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            List<QueueEntry> queue = queueDAO.getQueue();
            JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();

            for (QueueEntry entry : queue) {
                MediaFile file = mediaFileDAO.findById(entry.getFileId());
                if (file != null) {
                    arrayBuilder.add(Json.createObjectBuilder()
                            .add("logIndex", entry.getLogIndex())
                            .add("fileId", entry.getFileId())
                            .add("filename", file.getFilename())
                            .add("status", entry.getStatus())
                            .add("leaderId", entry.getLeaderId()));
                }
            }

            JsonObject result = Json.createObjectBuilder()
                    .add("success", true)
                    .add("queue", arrayBuilder)
                    .build();

            PrintWriter out = response.getWriter();
            out.print(result.toString());
            out.flush();

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonObject error = Json.createObjectBuilder()
                    .add("success", false)
                    .add("error", "Failed to fetch queue: " + e.getMessage())
                    .build();
            PrintWriter out = response.getWriter();
            out.print(error.toString());
            out.flush();
        }
    }
}
