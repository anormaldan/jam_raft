package com.jamraft.service;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.websocket.Session;
import java.io.StringWriter;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public class WebSocketBroadcaster {

    private static WebSocketBroadcaster instance;
    private final Set<Session> sessions = new CopyOnWriteArraySet<>();

    private WebSocketBroadcaster() {
    }

    public static synchronized WebSocketBroadcaster getInstance() {
        if (instance == null) {
            instance = new WebSocketBroadcaster();
        }
        return instance;
    }

    public void addSession(Session session) {
        sessions.add(session);
        System.out.println("WebSocket session added. Total sessions: " + sessions.size());
    }

    public void removeSession(Session session) {
        sessions.remove(session);
        System.out.println("WebSocket session removed. Total sessions: " + sessions.size());
    }

    public void broadcastLeaderChange(int leaderId) {
        JsonObject message = Json.createObjectBuilder()
                .add("event", "leaderChange")
                .add("leaderId", leaderId)
                .add("timestamp", System.currentTimeMillis())
                .build();
        broadcast(message.toString());
    }

    public void broadcastQueueUpdate() {
        JsonObject message = Json.createObjectBuilder()
                .add("event", "queueUpdate")
                .add("timestamp", System.currentTimeMillis())
                .build();
        broadcast(message.toString());
    }

    public void broadcastPlaybackStatus(String status, com.jamraft.model.MediaFile file) {
        jakarta.json.JsonObjectBuilder builder = Json.createObjectBuilder()
                .add("event", "playbackStatus")
                .add("status", status)
                .add("timestamp", System.currentTimeMillis());

        if (file != null) {
            builder.add("fileId", file.getFileId())
                    .add("filename", file.getFilename())
                    .add("type", file.getType());
        }

        JsonObject message = builder.build();
        broadcast(message.toString());
    }

    public void broadcastLibraryUpdate() {
        JsonObject message = Json.createObjectBuilder()
                .add("event", "libraryUpdate")
                .add("timestamp", System.currentTimeMillis())
                .build();
        broadcast(message.toString());
    }

    public void broadcastSync(JsonObject message) {
        broadcast(message.toString());
    }

    private void logDebug(String message) {
        try {
            // Usar ruta relativa desde el directorio temporal del sistema
            String userHome = System.getProperty("user.home");
            java.io.File logDir = new java.io.File(userHome, "jam-raft-logs");
            if (!logDir.exists()) {
                logDir.mkdirs();
            }
            java.io.File logFile = new java.io.File(logDir, "debug_raft.log");

            java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(logFile, true));
            pw.println(new java.util.Date() + ": [Broadcaster] " + message);
            pw.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sendToSession(Session session, JsonObject message) {
        if (session.isOpen()) {
            try {
                session.getBasicRemote().sendText(message.toString());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void broadcast(String message) {
        System.out.println("Broadcasting message: " + message);
        logDebug("Broadcasting message: " + message);
        for (Session session : sessions) {
            if (session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(message);
                } catch (Exception e) {
                    System.err.println("Error sending message to session " + session.getId() + ": " + e.getMessage());
                    logDebug("Error sending message to session " + session.getId() + ": " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }
}
