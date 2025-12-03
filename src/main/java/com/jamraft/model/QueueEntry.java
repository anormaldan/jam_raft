package com.jamraft.model;

/**
 * QueueEntry model
 */
public class QueueEntry {
    private int logIndex;
    private int fileId;
    private int leaderId;
    private String status; // pending, playing, paused, completed

    public QueueEntry() {
    }

    public QueueEntry(int logIndex, int fileId, int leaderId, String status) {
        this.logIndex = logIndex;
        this.fileId = fileId;
        this.leaderId = leaderId;
        this.status = status;
    }

    public int getLogIndex() {
        return logIndex;
    }

    public void setLogIndex(int logIndex) {
        this.logIndex = logIndex;
    }

    public int getFileId() {
        return fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public int getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(int leaderId) {
        this.leaderId = leaderId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    private String filename;

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }
}
