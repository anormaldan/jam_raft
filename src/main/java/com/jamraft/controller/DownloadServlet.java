package com.jamraft.controller;

import com.jamraft.dao.MediaFileDAO;
import com.jamraft.dao.RaftQueueDAO;
import com.jamraft.model.MediaFile;
import com.jamraft.model.QueueEntry;
import com.jamraft.service.raft.RaftService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class DownloadServlet extends HttpServlet {

    private final MediaFileDAO mediaFileDAO = new MediaFileDAO();
    private final RaftQueueDAO queueDAO = new RaftQueueDAO();
    private final RaftService raftService = RaftService.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || pathInfo.length() <= 1) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "File ID required");
            return;
        }

        try {
            int fileId = Integer.parseInt(pathInfo.substring(1));
            MediaFile mediaFile = mediaFileDAO.findById(fileId);

            if (mediaFile == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found");
                return;
            }

            QueueEntry playing = queueDAO.getCurrentlyPlaying();
            if (playing != null && playing.getFileId() == fileId) {
                // Allow everyone to download the currently playing file
                // if (!raftService.isLeader(userId)) {
                // response.sendError(HttpServletResponse.SC_FORBIDDEN,
                // "Only leader can download currently playing file");
                // return;
                // }
            }

            String uploadPath = getServletContext().getRealPath("") + File.separator + "media-files";
            File file = new File(uploadPath + File.separator + mediaFile.getServerPath());

            if (!file.exists()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found on server");
                return;
            }

            response.setContentType(getServletContext().getMimeType(file.getName()));
            response.setContentLength((int) file.length());
            response.setHeader("Content-Disposition", "inline; filename=\"" + mediaFile.getFilename() + "\"");

            try (FileInputStream in = new FileInputStream(file);
                    OutputStream out = response.getOutputStream()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid file ID");
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error downloading file");
        }
    }
}
