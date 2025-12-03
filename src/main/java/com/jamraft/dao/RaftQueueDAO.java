package com.jamraft.dao;

import com.jamraft.model.QueueEntry;
import com.jamraft.util.DatabaseUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RaftQueueDAO {

    public boolean appendEntry(QueueEntry entry) {
        String sql = "INSERT INTO RaftQueue (file_id, leader_id, status) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, entry.getFileId());
            stmt.setInt(2, entry.getLeaderId());
            stmt.setString(3, entry.getStatus());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    entry.setLogIndex(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<QueueEntry> getQueue() {
        List<QueueEntry> queue = new ArrayList<>();
        String sql = "SELECT rq.*, mf.filename FROM RaftQueue rq JOIN MediaFile mf ON rq.file_id = mf.file_id ORDER BY rq.log_index";
        try (Connection conn = DatabaseUtil.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                QueueEntry entry = new QueueEntry(
                        rs.getInt("log_index"),
                        rs.getInt("file_id"),
                        rs.getInt("leader_id"),
                        rs.getString("status"));
                entry.setFilename(rs.getString("filename"));
                queue.add(entry);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return queue;
    }

    public QueueEntry getCurrentlyPlaying() {
        String sql = "SELECT rq.*, mf.filename FROM RaftQueue rq JOIN MediaFile mf ON rq.file_id = mf.file_id WHERE rq.status = 'playing' LIMIT 1";
        try (Connection conn = DatabaseUtil.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                QueueEntry entry = new QueueEntry(
                        rs.getInt("log_index"),
                        rs.getInt("file_id"),
                        rs.getInt("leader_id"),
                        rs.getString("status"));
                entry.setFilename(rs.getString("filename"));
                return entry;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean updateStatus(int logIndex, String status) {
        String sql = "UPDATE RaftQueue SET status = ? WHERE log_index = ?";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, logIndex);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean setAllPaused() {
        String sql = "UPDATE RaftQueue SET status = 'paused' WHERE status = 'playing'";
        try (Connection conn = DatabaseUtil.getConnection();
                Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean clearQueue() {
        String sql = "DELETE FROM RaftQueue";
        try (Connection conn = DatabaseUtil.getConnection();
                Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean removeEntry(int logIndex) {
        String sql = "DELETE FROM RaftQueue WHERE log_index = ?";
        try (Connection conn = DatabaseUtil.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, logIndex);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
