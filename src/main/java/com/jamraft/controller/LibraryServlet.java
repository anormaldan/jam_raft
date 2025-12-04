package com.jamraft.controller;

import com.jamraft.dao.MediaFileDAO;
import com.jamraft.model.MediaFile;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

public class LibraryServlet extends HttpServlet {

    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            sendJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");

        try {
            // Get user's files
            List<MediaFile> userFiles = mediaFileDAO.findByUserId(userId);

            // Get all files
            List<MediaFile> allFiles = mediaFileDAO.findAll();

            // Build JSON response
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            jakarta.json.JsonArrayBuilder userFilesArray = jakarta.json.Json.createArrayBuilder();
            for (MediaFile file : userFiles) {
                userFilesArray.add(jakarta.json.Json.createObjectBuilder()
                        .add("fileId", file.getFileId())
                        .add("filename", file.getFilename())
                        .add("type", file.getType())
                        .add("userId", file.getUserId()));
            }

            jakarta.json.JsonArrayBuilder allFilesArray = jakarta.json.Json.createArrayBuilder();
            for (MediaFile file : allFiles) {
                allFilesArray.add(jakarta.json.Json.createObjectBuilder()
                        .add("fileId", file.getFileId())
                        .add("filename", file.getFilename())
                        .add("type", file.getType())
                        .add("userId", file.getUserId()));
            }

            jakarta.json.JsonObject jsonResponse = jakarta.json.Json.createObjectBuilder()
                    .add("success", true)
                    .add("userFiles", userFilesArray)
                    .add("allFiles", allFilesArray)
                    .build();

            response.getWriter().print(jsonResponse.toString());
            response.getWriter().flush();

        } catch (Exception e) {
            e.printStackTrace();
            sendJsonError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Error fetching library: " + e.getMessage());
        }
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

