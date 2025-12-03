package com.jamraft.controller;

import com.jamraft.dao.MediaFileDAO;
import com.jamraft.model.MediaFile;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.MultipartConfig;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@MultipartConfig(maxFileSize = 52428800, maxRequestSize = 52428800, fileSizeThreshold = 1048576)
public class UploadServlet extends HttpServlet {

    private static final String UPLOAD_DIRECTORY = "media-files";
    private static final String[] ALLOWED_TYPES = { "audio/mpeg", "audio/mp3", "video/mp4" };
    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int userId = (Integer) session.getAttribute("userId");

        try {
            String uploadPath = getServletContext().getRealPath("") + File.separator + UPLOAD_DIRECTORY;
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }

            Part filePart = request.getPart("file");
            if (filePart == null) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "No file uploaded");
                return;
            }

            String fileName = getSubmittedFileName(filePart);
            String contentType = filePart.getContentType();

            if (!isAllowedType(contentType)) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Only MP3 and MP4 files are allowed");
                return;
            }

            String uniqueFileName = System.currentTimeMillis() + "_" + fileName;
            String filePath = uploadPath + File.separator + uniqueFileName;

            File storeFile = new File(filePath);
            try (InputStream input = filePart.getInputStream()) {
                Files.copy(input, storeFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            MediaFile mediaFile = new MediaFile();
            mediaFile.setUserId(userId);
            mediaFile.setFilename(fileName);
            mediaFile.setServerPath(uniqueFileName);
            mediaFile.setType(contentType.contains("audio") ? "MP3" : "MP4");

            mediaFileDAO.createMediaFile(mediaFile);
            System.out.println("File uploaded: " + fileName + " by user " + userId);

            // Broadcast library update
            com.jamraft.service.WebSocketBroadcaster.getInstance().broadcastLibraryUpdate();

            // Return JSON success
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            jakarta.json.JsonObject jsonResponse = jakarta.json.Json.createObjectBuilder()
                    .add("success", true)
                    .add("message", "File uploaded successfully")
                    .add("fileId", mediaFile.getFileId())
                    .add("filename", mediaFile.getFilename())
                    .build();

            java.io.PrintWriter out = response.getWriter();
            out.print(jsonResponse.toString());
            out.flush();

        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            jakarta.json.JsonObject errorResponse = jakarta.json.Json.createObjectBuilder()
                    .add("success", false)
                    .add("error", "Error uploading file: " + e.getMessage())
                    .build();
            java.io.PrintWriter out = response.getWriter();
            out.print(errorResponse.toString());
            out.flush();
        }
    }

    private String getSubmittedFileName(Part part) {
        String contentDisposition = part.getHeader("content-disposition");
        String[] elements = contentDisposition.split(";");
        for (String element : elements) {
            if (element.trim().startsWith("filename")) {
                return element.substring(element.indexOf('=') + 1).trim().replace("\"", "");
            }
        }
        return "unknown";
    }

    private boolean isAllowedType(String contentType) {
        for (String type : ALLOWED_TYPES) {
            if (contentType.contains(type)) {
                return true;
            }
        }
        return false;
    }
}
