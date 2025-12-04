<%@ page contentType="text/html;charset=UTF-8" language="java" %>
    <%@ page import="java.util.List" %>
        <%@ page import="com.jamraft.model.MediaFile" %>
            <%@ page import="com.jamraft.model.QueueEntry" %>
                <!DOCTYPE html>
                <html lang="en">

                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>JAM-RAFT - Dashboard</title>
                    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/styles.css">
                </head>

                <body class="dashboard-page" data-user-id="<%= session.getAttribute("userId") %>">
                    <nav class="navbar">
                        <div class="nav-content">
                            <h1 class="logo">🎵 JAM-RAFT</h1>
                            <div class="nav-right">
                                <span class="username">👤 <%= session.getAttribute("username") %></span>
                                <span class="cluster-info">🌐 Cluster: <%= request.getAttribute("clusterSize") %>
                                        nodes</span>
                                <a href="<%= request.getContextPath() %>/logout" class="btn btn-secondary">Logout</a>
                            </div>
                        </div>
                    </nav>

                    <div class="container">
                        <!-- Leader Status -->
                        <div class="status-bar">
                            <% Boolean isLeader=(Boolean) request.getAttribute("isLeader"); %>
                                <% Integer leaderId=(Integer) request.getAttribute("leaderId"); %>

                                    <% if (isLeader !=null && isLeader) { %>
                                        <div class="status-badge leader">👑 You are the LEADER</div>
                                        <% } else { %>
                                            <div class="status-badge follower">👥 Follower (Leader: User #<%= leaderId
                                                    !=null ? leaderId : "None" %>)</div>
                                            <% } %>

                                                <div class="connection-status" id="ws-status">
                                                    <span class="status-dot"></span>
                                                    <span id="ws-text">Connecting...</span>
                                                </div>

                                                <!-- Claim Leadership Button (only visible when no leader) -->
                                                <% if (leaderId == null) { %>
                                                    <button class="btn btn-warning" id="claim-leadership-btn" onclick="claimLeadership()">
                                                        👑 Become Leader
                                                    </button>
                                                <% } %>
                        </div>

                        <div class="grid">
                            <!-- Global Queue -->
                            <div class="card queue-card">
                                <h2>🎼 Global Playback Queue</h2>

                                <div class="media-player" id="media-player">
                                    <div class="player-info">
                                        <span id="now-playing">No media playing</span>
                                    </div>
                                    <audio id="audio-player" controls style="display: none; width: 100%; margin-top: 10px;"></audio>
                                    <video id="video-player" controls style="display: none; width: 100%; max-height: 400px; margin-top: 10px;"></video>
                                </div>

                                <% if (isLeader !=null && isLeader) { %>
                                    <div class="leader-controls">
                                        <button type="button" class="btn btn-success" onclick="playQueue()">▶
                                            Play</button>
                                        <button type="button" class="btn btn-warning" onclick="pauseQueue()">⏸
                                            Pause</button>
                                    </div>
                                    <% } %>

                                        <div class="queue-list" id="queue-list">
                                            <% List<QueueEntry> queue = (List<QueueEntry>)
                                                    request.getAttribute("queue");
                                                    if (queue != null && !queue.isEmpty()) {
                                                    for (QueueEntry entry : queue) {
                                                    %>
                                                    <div class="queue-item <%= entry.getStatus() %>">
                                                        <span class="queue-filename">
                                                            <%= entry.getFilename() %>
                                                        </span>
                                                        <span class="queue-status">
                                                            <%= entry.getStatus() %>
                                                        </span>
                                                    </div>
                                                    <% } } else { %>
                                                        <p class="empty-state">Queue is empty</p>
                                                        <% } %>
                                        </div>
                            </div>

                            <!-- Upload Section -->
                            <div class="card upload-card">
                                <h2>📤 Upload Media</h2>
                                <form action="<%= request.getContextPath() %>/media/upload" method="post"
                                    enctype="multipart/form-data" class="upload-form">
                                    <div class="file-input-wrapper">
                                        <input type="file" id="file-input" name="file" accept=".mp3,.mp4" required>
                                        <label for="file-input" class="file-label">
                                            <span id="file-name">Choose MP3 or MP4 file...</span>
                                        </label>
                                    </div>
                                    <button type="submit" class="btn btn-primary">Upload</button>
                                </form>
                            </div>

                            <!-- My Media Library -->
                            <div class="card library-card">
                                <h2>📚 My Media Library</h2>
                                <div class="media-list">
                                    <% List<MediaFile> userFiles = (List<MediaFile>) request.getAttribute("userFiles");
                                            if (userFiles != null && !userFiles.isEmpty()) {
                                            for (MediaFile file : userFiles) {
                                            %>
                                            <div class="media-item">
                                                <span class="media-icon">
                                                    <%= file.getType().equals("MP3") ? "🎵" : "🎬" %>
                                                </span>
                                                <span class="media-name">
                                                    <%= file.getFilename() %>
                                                </span>
                                                <div class="media-actions">
                                                    <% if (isLeader !=null && isLeader) { %>
                                                        <button class="btn btn-sm"
                                                            onclick="addToQueue(<%= file.getFileId() %>)">+
                                                            Queue</button>
                                                        <% } %>
                                                            <a href="<%= request.getContextPath() %>/media/download/<%= file.getFileId() %>"
                                                                class="btn btn-sm">Download</a>
                                                </div>
                                            </div>
                                            <% } } else { %>
                                                <p class="empty-state">No files uploaded yet</p>
                                                <% } %>
                                </div>
                            </div>

                            <!-- All Media (for adding to queue) -->
                            <% if (isLeader !=null && isLeader) { %>
                                <div class="card all-media-card">
                                    <h2>🌍 All Available Media</h2>
                                    <div class="media-list">
                                        <% List<MediaFile> allFiles = (List<MediaFile>)
                                                request.getAttribute("allFiles");
                                                if (allFiles != null && !allFiles.isEmpty()) {
                                                for (MediaFile file : allFiles) {
                                                %>
                                                <div class="media-item">
                                                    <span class="media-icon">
                                                        <%= file.getType().equals("MP3") ? "🎵" : "🎬" %>
                                                    </span>
                                                    <span class="media-name">
                                                        <%= file.getFilename() %>
                                                    </span>
                                                    <button class="btn btn-sm"
                                                        onclick="addToQueue(<%= file.getFileId() %>)">+ Add to
                                                        Queue</button>
                                                </div>
                                                <% } } %>
                                    </div>
                                </div>
                                <% } %>
                        </div>
                    </div>

                    <!-- Modal de notificación -->
                    <div id="uploadModal" class="modal">
                        <div class="modal-content">
                            <span class="close-modal">&times;</span>
                            <div class="modal-icon" id="modalIcon"></div>
                            <h3 id="modalTitle"></h3>
                            <p id="modalMessage"></p>
                            <button class="btn btn-primary" id="modalBtn">OK</button>
                        </div>
                    </div>

                    <script src="<%= request.getContextPath() %>/js/app.js"></script>
                </body>

                </html>