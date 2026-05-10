package dao;

import db.DBConnection;
import model.Supplier;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {

    // ── ADD SUPPLIER ─────────────────────────────────────────────────────────
    public boolean addSupplier(Supplier s) throws SQLException {
        String sql = "INSERT INTO suppliers (name, contact, email, phone, address) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getName());
            ps.setString(2, s.getContact().equals("—") ? null : s.getContact());
            ps.setString(3, s.getEmail().equals("—")   ? null : s.getEmail());
            ps.setString(4, s.getPhone().equals("—")   ? null : s.getPhone());
            ps.setString(5, s.getAddress().equals("—") ? null : s.getAddress());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) s.setId(keys.getInt(1));
                return true;
            }
            return false;
        }
    }

    // ── GET ALL SUPPLIERS ────────────────────────────────────────────────────
    public List<Supplier> getAllSuppliers() throws SQLException {
        List<Supplier> list = new ArrayList<>();
        String sql = "SELECT * FROM suppliers ORDER BY id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET SUPPLIER BY ID ───────────────────────────────────────────────────
    public Supplier getSupplierById(int id) throws SQLException {
        String sql = "SELECT * FROM suppliers WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        }
    }

    // ── UPDATE SUPPLIER ──────────────────────────────────────────────────────
    public boolean updateSupplier(Supplier s) throws SQLException {
        String sql = "UPDATE suppliers SET name=?, contact=?, email=?, phone=?, address=? WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setString(2, s.getContact());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getAddress());
            ps.setInt(6, s.getId());
            return ps.executeUpdate() > 0;
        }
    }

    // ── DELETE SUPPLIER ──────────────────────────────────────────────────────
    public boolean deleteSupplier(int id) throws SQLException {
        String sql = "DELETE FROM suppliers WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int getSupplierCount() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM suppliers")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        return new Supplier(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("contact"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("address")
        );
    }
}
