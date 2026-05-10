package dao;

import db.DBConnection;
import model.Order;
import model.Order.OrderType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO {

    // ── ADD ORDER (adjusts product quantity automatically) ───────────────────
    public boolean addOrder(Order o) throws SQLException {
        Connection con = DBConnection.getConnection();
        con.setAutoCommit(false);
        try {
            // Fetch current stock
            String checkSql = "SELECT quantity FROM products WHERE id=? FOR UPDATE";
            int currentQty;
            try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                ps.setInt(1, o.getProductId());
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) throw new SQLException("Product not found: ID " + o.getProductId());
                currentQty = rs.getInt("quantity");
            }

            // Guard: OUT order must not exceed stock
            if (o.getOrderType() == OrderType.OUT && o.getQuantity() > currentQty) {
                con.rollback();
                throw new SQLException("Insufficient stock. Available: " + currentQty + ", Requested: " + o.getQuantity());
            }

            // Insert order record
            String insertSql = "INSERT INTO orders (product_id, quantity, order_type, notes) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, o.getProductId());
                ps.setInt(2, o.getQuantity());
                ps.setString(3, o.getOrderType().name());
                ps.setString(4, o.getNotes().equals("—") ? null : o.getNotes());
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) o.setId(keys.getInt(1));
            }

            // Adjust product quantity
            int newQty = o.getOrderType() == OrderType.IN
                    ? currentQty + o.getQuantity()
                    : currentQty - o.getQuantity();
            String updateSql = "UPDATE products SET quantity=? WHERE id=?";
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setInt(1, newQty);
                ps.setInt(2, o.getProductId());
                ps.executeUpdate();
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    // ── GET ALL ORDERS (with product name) ───────────────────────────────────
    public List<Order> getAllOrders() throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, p.name AS product_name "
                   + "FROM orders o "
                   + "LEFT JOIN products p ON o.product_id = p.id "
                   + "ORDER BY o.order_date DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET RECENT N ORDERS ──────────────────────────────────────────────────
    public List<Order> getRecentOrders(int limit) throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, p.name AS product_name "
                   + "FROM orders o "
                   + "LEFT JOIN products p ON o.product_id = p.id "
                   + "ORDER BY o.order_date DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET ORDERS BY TYPE ───────────────────────────────────────────────────
    public List<Order> getOrdersByType(OrderType type) throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, p.name AS product_name "
                   + "FROM orders o "
                   + "LEFT JOIN products p ON o.product_id = p.id "
                   + "WHERE o.order_type = ? "
                   + "ORDER BY o.order_date DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, type.name());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET ORDERS FOR A PRODUCT ─────────────────────────────────────────────
    public List<Order> getOrdersByProduct(int productId) throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, p.name AS product_name "
                   + "FROM orders o "
                   + "LEFT JOIN products p ON o.product_id = p.id "
                   + "WHERE o.product_id = ? "
                   + "ORDER BY o.order_date DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── STATS ────────────────────────────────────────────────────────────────
    public int getTotalOrderCount() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM orders")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getTotalUnitsByType(OrderType type) throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity),0) FROM orders WHERE order_type=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, type.name());
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ── ROW MAPPER ───────────────────────────────────────────────────────────
    private Order mapRow(ResultSet rs) throws SQLException {
        return new Order(
            rs.getInt("id"),
            rs.getInt("product_id"),
            rs.getString("product_name"),
            rs.getInt("quantity"),
            OrderType.valueOf(rs.getString("order_type")),
            rs.getString("notes"),
            rs.getTimestamp("order_date")
        );
    }
}
