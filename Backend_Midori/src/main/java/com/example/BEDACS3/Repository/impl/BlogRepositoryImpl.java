package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.BlogRepository;
import com.example.BEDACS3.Repository.entity.BlogEntity;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class BlogRepositoryImpl implements BlogRepository {

    @Override
    public List<BlogEntity> getAllBlogs() {
        List<BlogEntity> listBlogs = new ArrayList<>();
        // Only return published blogs for customers
        String sql = "SELECT id, title, description, content, image, category_id, created_at, status, author, updated_at " +
                     "FROM blogs WHERE status = 1 OR status IS NULL ORDER BY created_at DESC";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listBlogs.add(mapResultSetToEntity(rs));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return listBlogs;
    }

    @Override
    public List<BlogEntity> findAllAdmin() {
        List<BlogEntity> listBlogs = new ArrayList<>();
        String sql = "SELECT id, title, description, content, image, category_id, created_at, status, author, updated_at " +
                     "FROM blogs ORDER BY created_at DESC";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listBlogs.add(mapResultSetToEntity(rs));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return listBlogs;
    }

    @Override
    public BlogEntity findById(int id) {
        String sql = "SELECT id, title, description, content, image, category_id, created_at, status, author, updated_at " +
                     "FROM blogs WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToEntity(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public int insert(BlogEntity blog) {
        String sql = "INSERT INTO blogs (title, description, content, image, category_id, status, author, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, blog.getTitle());
            ps.setString(2, blog.getDescription());
            ps.setString(3, blog.getContent());
            ps.setString(4, blog.getImage());
            if (blog.getCategoryId() != null) ps.setInt(5, blog.getCategoryId());
            else ps.setNull(5, Types.INTEGER);
            ps.setInt(6, blog.getStatus() != null ? blog.getStatus() : 1);
            ps.setString(7, blog.getAuthor() != null ? blog.getAuthor() : "Admin");

            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    @Override
    public boolean update(BlogEntity blog) {
        String sql = "UPDATE blogs SET title = ?, description = ?, content = ?, image = ?, " +
                     "category_id = ?, status = ?, author = ?, updated_at = NOW() WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, blog.getTitle());
            ps.setString(2, blog.getDescription());
            ps.setString(3, blog.getContent());
            ps.setString(4, blog.getImage());
            if (blog.getCategoryId() != null) ps.setInt(5, blog.getCategoryId());
            else ps.setNull(5, Types.INTEGER);
            ps.setInt(6, blog.getStatus() != null ? blog.getStatus() : 1);
            ps.setString(7, blog.getAuthor() != null ? blog.getAuthor() : "Admin");
            ps.setInt(8, blog.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean delete(int id) {
        String sql = "DELETE FROM blogs WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private BlogEntity mapResultSetToEntity(ResultSet rs) throws SQLException {
        BlogEntity entity = new BlogEntity();
        entity.setId(rs.getInt("id"));
        entity.setTitle(rs.getString("title"));
        entity.setDescription(rs.getString("description"));
        entity.setContent(rs.getString("content"));
        entity.setImage(rs.getString("image"));

        int categoryId = rs.getInt("category_id");
        if (rs.wasNull()) {
            entity.setCategoryId(null);
        } else {
            entity.setCategoryId(categoryId);
        }

        entity.setCreatedAt(rs.getTimestamp("created_at"));

        try {
            entity.setStatus(rs.getInt("status"));
        } catch (SQLException ignored) {}
        try {
            entity.setAuthor(rs.getString("author"));
        } catch (SQLException ignored) {}
        try {
            entity.setUpdatedAt(rs.getTimestamp("updated_at"));
        } catch (SQLException ignored) {}

        return entity;
    }
}
