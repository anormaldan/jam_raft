package com.jamraft.model;

/**
 * MediaFile model
 */
public class MediaFile {
    private int fileId;
    private int userId;
    private String filename;
    private String serverPath;
    private String type; // MP3 or MP4

    public MediaFile() {
    }

    public MediaFile(int fileId, int userId, String filename, String serverPath, String type) {
        this.fileId = fileId;
        this.userId = userId;
        this.filename = filename;
        this.serverPath = serverPath;
        this.type = type;
    }

    public int getFileId() {
        return fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getServerPath() {
        return serverPath;
    }

    public void setServerPath(String serverPath) {
        this.serverPath = serverPath;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
