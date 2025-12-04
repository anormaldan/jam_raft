package com.jamraft.websocket;

import com.jamraft.service.WebSocketBroadcaster;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;

@ServerEndpoint("/ws/state")
public class StateWebSocketV2 {

    private final WebSocketBroadcaster broadcaster = WebSocketBroadcaster.getInstance();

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
            pw.println(new java.util.Date() + ": [WebSocket] " + message);
            pw.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @OnOpen
    public void onOpen(Session session) {
        try {
            broadcaster.addSession(session);
            System.out.println("WebSocket opened: " + session.getId());
            logDebug("WebSocket opened: " + session.getId());

            // Send initial state
            com.jamraft.service.raft.RaftService.getInstance().sendInitialState(session);
        } catch (Exception e) {
            System.err.println("Error in onOpen: " + e.getMessage());
            logDebug("Error in onOpen: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        broadcaster.removeSession(session);
        String msg = "WebSocket closed: " + session.getId() + " Reason: " + reason.getReasonPhrase() + " Code: "
                + reason.getCloseCode();
        System.out.println(msg);
        logDebug(msg);

        // Extract userId from query string and unregister node
        String queryString = session.getQueryString();
        if (queryString != null && queryString.contains("userId=")) {
            try {
                String userIdStr = queryString.split("userId=")[1].split("&")[0];

                // Validate that userIdStr is not "null" or empty
                if (userIdStr != null && !userIdStr.isEmpty() && !"null".equals(userIdStr) && !"undefined".equals(userIdStr)) {
                    int userId = Integer.parseInt(userIdStr);
                    com.jamraft.service.raft.RaftService.getInstance().unregisterNode(userId);
                    System.out.println("Unregistered node for user: " + userId);
                    logDebug("Unregistered node for user: " + userId);
                } else {
                    System.out.println("Skipping unregister: Invalid userId in query string: " + userIdStr);
                    logDebug("Skipping unregister: Invalid userId in query string: " + userIdStr);
                }
            } catch (NumberFormatException e) {
                System.err.println("Error parsing userId: " + e.getMessage());
                logDebug("Error parsing userId: " + e.getMessage());
            } catch (Exception e) {
                System.err.println("Error unregistering node: " + e.getMessage());
                logDebug("Error unregistering node: " + e.getMessage());
            }
        } else {
            System.out.println("No userId found in query string, skipping unregister");
            logDebug("No userId found in query string, skipping unregister");
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        System.err.println("WebSocket error: " + throwable.getMessage());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        if ("ping".equals(message)) {
            try {
                session.getBasicRemote().sendText("pong");
            } catch (java.io.IOException e) {
                e.printStackTrace();
            }
            return;
        }

        // Handle JSON messages
        try {
            jakarta.json.JsonReader reader = jakarta.json.Json.createReader(new java.io.StringReader(message));
            jakarta.json.JsonObject json = reader.readObject();
            String event = json.getString("event");

            if ("syncPlayback".equals(event)) {
                // Verify leader
                String queryString = session.getQueryString();
                if (queryString != null && queryString.contains("userId=")) {
                    String userIdStr = queryString.split("userId=")[1].split("&")[0];
                    int userId = Integer.parseInt(userIdStr);

                    if (com.jamraft.service.raft.RaftService.getInstance().isLeader(userId)) {
                        // Broadcast to all
                        broadcaster.broadcastSync(json);
                    }
                }
            }
        } catch (Exception e) {
            // Ignore non-JSON or invalid messages
            // logDebug("Ignored invalid message: " + message);
        }
    }
}
