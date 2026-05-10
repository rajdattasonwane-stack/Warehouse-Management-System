package dao;

import db.DBConnection;
import model.Warehouse;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WarehouseDAO {

    // ── ADD WAREHOUSE ────────────────────────────────────────────────────────
    public boolean addWarehouse(Warehouse w) throws SQLException {
        String sql = "INSERT INTO warehouses (name, location, capacity) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, w.getName());
            ps.setString(2, w.getLocation().equals("—") ? null : w.getLocation());
            ps.setInt(3, w.getCapacity());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) w.setId(keys.getInt(1));
                return true;
            }
            return false;
        }
    }

    // ── GET ALL WAREHOUSES (with used stock computed from products) ───────────
    public List<Warehouse> getAllWarehouses() throws SQLException {
        List<Warehouse> list = new ArrayList<>();
        String sql = "SELECT w.*, COALESCE(SUM(p.quantity), 0) AS used_stock "
                   + "FROM warehouses w "
                   + "LEFT JOIN products p ON p.warehouse_id = w.id "
                   + "GROUP BY w.id ORDER BY w.id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET WAREHOUSE BY ID ──────────────────────────────────────────────────
    public Warehouse getWarehouseById(int id) throws SQLException {
        String sql = "SELECT w.*, COALESCE(SUM(p.quantity), 0) AS used_stock "
                   + "FROM warehouses w "
                   + "LEFT JOIN products p ON p.warehouse_id = w.id "
                   + "WHERE w.id = ? GROUP BY w.id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        }
    }

    // ── UPDATE WAREHOUSE ─────────────────────────────────────────────────────
    public boolean updateWarehouse(Warehouse w) throws SQLException {
        String sql = "UPDATE warehouses SET name=?, location=?, capacity=? WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, w.getName());
            ps.setString(2, w.getLocation());
            ps.setInt(3, w.getCapacity());
            ps.setInt(4, w.getId());
            return ps.executeUpdate() > 0;
        }
    }

    // ── DELETE WAREHOUSE ─────────────────────────────────────────────────────
    public boolean deleteWarehouse(int id) throws SQLException {
        String sql = "DELETE FROM warehouses WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int getWarehouseCount() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM warehouses")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Warehouse mapRow(ResultSet rs) throws SQLException {
        return new Warehouse(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("location"),
            rs.getInt("capacity"),
            rs.getInt("used_stock")
        );
    }
}
