package com.jamraft.service.raft;

import com.jamraft.dao.RaftQueueDAO;
import com.jamraft.model.QueueEntry;
import com.jamraft.service.WebSocketBroadcaster;

import java.util.*;
import java.util.concurrent.*;

public class RaftService {

    private static RaftService instance;
    private final Map<Integer, RaftNode> nodes = new java.util.LinkedHashMap<>(); // Mantiene orden de inserción
    private final RaftQueueDAO queueDAO = new RaftQueueDAO();
    private final com.jamraft.dao.MediaFileDAO mediaFileDAO = new com.jamraft.dao.MediaFileDAO();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    private RaftService() {
        startElectionMonitor();
        startHeartbeatSender();
    }

    public static synchronized RaftService getInstance() {
        if (instance == null) {
            instance = new RaftService();
        }
        return instance;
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
            pw.println(new java.util.Date() + ": " + message);
            pw.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void registerNode(int userId) {
        logDebug("Registering node: " + userId);
        if (!nodes.containsKey(userId)) {
            RaftNode node = new RaftNode(userId);
            nodes.put(userId, node);
            System.out.println("Registered node " + userId + " to Raft cluster. Total nodes: " + nodes.size());
            logDebug("Node " + userId + " registered. Total nodes: " + nodes.size());

            // Solo convertir en líder si es el primer nodo Y no hay líder actual
            if (nodes.size() == 1 || getLeaderId() == null) {
                // Elegir el nodo con el ID más bajo como líder
                RaftNode lowestIdNode = null;
                int minId = Integer.MAX_VALUE;

                for (RaftNode n : nodes.values()) {
                    if (n.getNodeId() < minId) {
                        minId = n.getNodeId();
                        lowestIdNode = n;
                    }
                }

                if (lowestIdNode != null) {
                    lowestIdNode.becomeLeader();
                    WebSocketBroadcaster.getInstance().broadcastLeaderChange(lowestIdNode.getNodeId());
                    logDebug("Node " + lowestIdNode.getNodeId() + " became LEADER (lowest ID)");
                }
            } else {
                logDebug("Node " + userId + " registered as follower. Current leader: " + getLeaderId());
            }
        } else {
            logDebug("Node " + userId + " already registered. Leader: " + getLeaderId());
        }
    }

    public synchronized void unregisterNode(int userId) {
        logDebug("Unregistering node: " + userId);
        RaftNode node = nodes.remove(userId);
        if (node != null) {
            System.out.println("Unregistered node " + userId + " from Raft cluster. Remaining nodes: " + nodes.size());
            logDebug("Node " + userId + " removed. Remaining: " + nodes.size());

            if (node.getState() == RaftNode.State.LEADER && !nodes.isEmpty()) {
                System.out.println("Leader left, triggering election");
                logDebug("Leader left. Triggering election.");
                triggerElection();
            }
        } else {
            logDebug("Node " + userId + " not found to unregister");
        }
    }

    private void startElectionMonitor() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkElections();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private void startHeartbeatSender() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                sendHeartbeats();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private synchronized void checkElections() {
        for (RaftNode node : nodes.values()) {
            if (node.getState() == RaftNode.State.FOLLOWER && node.isElectionTimeout()) {
                node.startElection();
                conductElection(node);
            }
        }
    }

    private void conductElection(RaftNode candidate) {
        int term = candidate.getCurrentTerm();
        int candidateId = candidate.getNodeId();

        for (RaftNode node : nodes.values()) {
            if (node.getNodeId() != candidateId) {
                if (node.requestVote(candidateId, term)) {
                    candidate.receiveVote();
                }
            }
        }

        if (candidate.hasMajority(nodes.size())) {
            makeLeader(candidate);
        }
    }

    private void makeLeader(RaftNode node) {
        for (RaftNode n : nodes.values()) {
            if (n.getNodeId() != node.getNodeId()) {
                n.becomeFollower();
            }
        }
        node.becomeLeader();
        WebSocketBroadcaster.getInstance().broadcastLeaderChange(node.getNodeId());
    }

    private synchronized void sendHeartbeats() {
        RaftNode leader = getLeaderNode();
        if (leader != null) {
            int term = leader.getCurrentTerm();
            int leaderId = leader.getNodeId();

            for (RaftNode node : nodes.values()) {
                if (node.getNodeId() != leaderId) {
                    node.receiveHeartbeat(leaderId, term);
                }
            }
            leader.updateHeartbeat();
        }
    }

    private void triggerElection() {
        if (!nodes.isEmpty()) {
            // Elegir el nodo con el ID más bajo (primero registrado) como líder
            RaftNode newLeader = null;
            int minId = Integer.MAX_VALUE;

            for (RaftNode node : nodes.values()) {
                if (node.getNodeId() < minId) {
                    minId = node.getNodeId();
                    newLeader = node;
                }
            }

            if (newLeader != null) {
                newLeader.startElection();
                conductElection(newLeader);
                logDebug("Election triggered. New leader: " + newLeader.getNodeId() + " (lowest ID)");
            }
        }
    }

    private RaftNode getLeaderNode() {
        for (RaftNode node : nodes.values()) {
            if (node.getState() == RaftNode.State.LEADER) {
                return node;
            }
        }
        return null;
    }

    public Integer getLeaderId() {
        RaftNode leader = getLeaderNode();
        return leader != null ? leader.getNodeId() : null;
    }

    public synchronized boolean claimLeadership(int userId) {
        logDebug("User " + userId + " attempting to claim leadership");

        // Solo permitir si no hay líder actual
        if (getLeaderId() != null) {
            logDebug("Claim denied: Leader already exists (" + getLeaderId() + ")");
            return false;
        }

        // Verificar que el nodo exista
        RaftNode node = nodes.get(userId);
        if (node == null) {
            logDebug("Claim denied: Node " + userId + " not found");
            return false;
        }

        // Convertir en líder
        node.becomeLeader();
        WebSocketBroadcaster.getInstance().broadcastLeaderChange(userId);
        logDebug("User " + userId + " claimed leadership successfully");
        System.out.println("User " + userId + " manually claimed leadership");

        return true;
    }

    public int getClusterSize() {
        return nodes.size();
    }

    public boolean isLeader(int userId) {
        Integer leaderId = getLeaderId();
        boolean result = leaderId != null && leaderId == userId;
        logDebug("isLeader check for userId=" + userId + ". Current Leader=" + leaderId + ". Result=" + result);
        return result;
    }

    public synchronized boolean addToQueue(int userId, int fileId) {
        logDebug("addToQueue requested by " + userId);
        if (!isLeader(userId)) {
            logDebug("addToQueue denied: " + userId + " is not leader");
            return false;
        }

        QueueEntry entry = new QueueEntry();
        entry.setFileId(fileId);
        entry.setLeaderId(userId);
        entry.setStatus("pending");

        if (queueDAO.appendEntry(entry)) {
            WebSocketBroadcaster.getInstance().broadcastQueueUpdate();
            return true;
        }
        return false;
    }

    public synchronized boolean playQueue(int userId) {
        logDebug("playQueue requested by " + userId);
        if (!isLeader(userId)) {
            logDebug("playQueue denied: " + userId + " is not leader");
            return false;
        }

        queueDAO.setAllPaused();
        List<QueueEntry> queue = queueDAO.getQueue();
        if (!queue.isEmpty()) {
            QueueEntry first = queue.get(0);
            queueDAO.updateStatus(first.getLogIndex(), "playing");

            com.jamraft.model.MediaFile file = mediaFileDAO.findById(first.getFileId());
            WebSocketBroadcaster.getInstance().broadcastPlaybackStatus("playing", file);
            return true;
        }
        return false;
    }

    public synchronized boolean pauseQueue(int userId) {
        logDebug("pauseQueue requested by " + userId);
        if (!isLeader(userId)) {
            logDebug("pauseQueue denied: " + userId + " is not leader");
            return false;
        }

        queueDAO.setAllPaused();
        WebSocketBroadcaster.getInstance().broadcastPlaybackStatus("paused", null);
        return true;
    }

    public synchronized boolean removeFromQueue(int userId, int logIndex) {
        logDebug("removeFromQueue requested by " + userId + " for index " + logIndex);
        if (!isLeader(userId)) {
            logDebug("removeFromQueue denied: " + userId + " is not leader");
            return false;
        }

        if (queueDAO.removeEntry(logIndex)) {
            WebSocketBroadcaster.getInstance().broadcastQueueUpdate();
            return true;
        }
        return false;
    }

    public void sendInitialState(jakarta.websocket.Session session) {
        try {
            logDebug("Sending initial state to session: " + session.getId());

            // Send leader info
            Integer leaderId = getLeaderId();
            jakarta.json.JsonObjectBuilder leaderBuilder = jakarta.json.Json.createObjectBuilder()
                    .add("event", "leaderChange")
                    .add("timestamp", System.currentTimeMillis());

            if (leaderId != null) {
                leaderBuilder.add("leaderId", leaderId);
            } else {
                // Send -1 to indicate no leader
                leaderBuilder.add("leaderId", -1);
                logDebug("No leader found, sending -1");
            }

            WebSocketBroadcaster.getInstance().sendToSession(session, leaderBuilder.build());

            // Send queue update (client will fetch)
            jakarta.json.JsonObject queueMsg = jakarta.json.Json.createObjectBuilder()
                    .add("event", "queueUpdate")
                    .add("timestamp", System.currentTimeMillis())
                    .build();
            WebSocketBroadcaster.getInstance().sendToSession(session, queueMsg);

            // Send playback status if playing
            List<QueueEntry> queue = queueDAO.getQueue();
            for (QueueEntry entry : queue) {
                if ("playing".equals(entry.getStatus())) {
                    com.jamraft.model.MediaFile file = mediaFileDAO.findById(entry.getFileId());
                    if (file != null) {
                        jakarta.json.JsonObject playbackMsg = jakarta.json.Json.createObjectBuilder()
                                .add("event", "playbackStatus")
                                .add("status", "playing")
                                .add("fileId", file.getFileId())
                                .add("filename", file.getFilename())
                                .add("type", file.getType())
                                .add("timestamp", System.currentTimeMillis())
                                .build();
                        WebSocketBroadcaster.getInstance().sendToSession(session, playbackMsg);
                    }
                    break;
                }
            }
            logDebug("Initial state sent successfully");
        } catch (Exception e) {
            System.err.println("Error sending initial state: " + e.getMessage());
            e.printStackTrace();
            logDebug("Error sending initial state: " + e.getMessage());
        }
    }

    public synchronized boolean finishPlayback(int userId) {
        logDebug("finishPlayback requested by " + userId);
        if (!isLeader(userId)) {
            logDebug("finishPlayback denied: " + userId + " is not leader");
            return false;
        }

        List<QueueEntry> queue = queueDAO.getQueue();
        if (!queue.isEmpty()) {
            // Remove the currently playing item (head)
            QueueEntry current = queue.get(0);
            if (queueDAO.removeEntry(current.getLogIndex())) {
                logDebug("Removed finished item: " + current.getFilename());
                WebSocketBroadcaster.getInstance().broadcastQueueUpdate();

                // Play next if available
                List<QueueEntry> updatedQueue = queueDAO.getQueue();
                if (!updatedQueue.isEmpty()) {
                    QueueEntry next = updatedQueue.get(0);
                    queueDAO.updateStatus(next.getLogIndex(), "playing");
                    com.jamraft.model.MediaFile file = mediaFileDAO.findById(next.getFileId());
                    WebSocketBroadcaster.getInstance().broadcastPlaybackStatus("playing", file);
                } else {
                    WebSocketBroadcaster.getInstance().broadcastPlaybackStatus("paused", null);
                }
                return true;
            }
        }
        return false;
    }
}
