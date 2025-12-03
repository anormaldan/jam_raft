package com.jamraft.controller;

import com.jamraft.dao.MediaFileDAO;
import com.jamraft.model.MediaFile;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class LibraryAPIServlet extends HttpServlet {

    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            List<MediaFile> files = mediaFileDAO.findAll();
            JsonArrayBuilder arrayBuilder = Json.createArrayBuilder();

            for (MediaFile file : files) {
                arrayBuilder.add(Json.createObjectBuilder()
                        .add("fileId", file.getFileId())
                        .add("filename", file.getFilename())
                        .add("type", file.getType())
                        .add("uploadedBy", file.getUserId()));
            }

            JsonObject result = Json.createObjectBuilder()
                    .add("success", true)
                    .add("files", arrayBuilder)
                    .build();

            PrintWriter out = response.getWriter();
            out.print(result.toString());
            out.flush();

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JsonObject error = Json.createObjectBuilder()
                    .add("success", false)
                    .add("error", "Failed to fetch library: " + e.getMessage())
                    .build();
            PrintWriter out = response.getWriter();
            out.print(error.toString());
            out.flush();
        }
    }
}
