package com.jamraft.dao;

import com.jamraft.model.MediaFile;
import com.jamraft.util.DatabaseUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MediaFileDAO {

    public boolean createMediaFile(MediaFile mediaFile) {
        String sql = "INSERT INTO MediaFile (user_id, filename, server_path, type) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, mediaFile.getUserId());
            stmt.setString(2, mediaFile.getFilename());
            stmt.setString(3, mediaFile.getServerPath());
            stmt.setString(4, mediaFile.getType());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    mediaFile.setFileId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public MediaFile findById(int fileId) {
        String sql = "SELECT * FROM MediaFile WHERE file_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new MediaFile(
                        rs.getInt("file_id"),
                        rs.getInt("user_id"),
                        rs.getString("filename"),
                        rs.getString("server_path"),
                        rs.getString("type"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<MediaFile> findByUserId(int userId) {
        List<MediaFile> files = new ArrayList<>();
        String sql = "SELECT * FROM MediaFile WHERE user_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                files.add(new MediaFile(
                        rs.getInt("file_id"),
                        rs.getInt("user_id"),
                        rs.getString("filename"),
                        rs.getString("server_path"),
                        rs.getString("type")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return files;
    }

    public List<MediaFile> findAll() {
        List<MediaFile> files = new ArrayList<>();
        String sql = "SELECT * FROM MediaFile";
        try (Connection conn = DatabaseUtil.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                files.add(new MediaFile(
                        rs.getInt("file_id"),
                        rs.getInt("user_id"),
                        rs.getString("filename"),
                        rs.getString("server_path"),
                        rs.getString("type")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return files;
    }

    public boolean deleteById(int fileId) {
        String sql = "DELETE FROM MediaFile WHERE file_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
