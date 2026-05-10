package dao;

import db.DBConnection;
import model.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {

    // ── ADD PRODUCT ──────────────────────────────────────────────────────────
    public boolean addProduct(Product p) throws SQLException {
        String sql = "INSERT INTO products (name, sku, category, price, quantity, reorder_level, supplier_id, warehouse_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, p.getName());
            ps.setString(2, p.getSku());
            ps.setString(3, p.getCategory());
            ps.setDouble(4, p.getPrice());
            ps.setInt(5,    p.getQuantity());
            ps.setInt(6,    p.getReorderLevel());

            if (p.getSupplierId() > 0) ps.setInt(7, p.getSupplierId());
            else                       ps.setNull(7, Types.INTEGER);

            if (p.getWarehouseId() > 0) ps.setInt(8, p.getWarehouseId());
            else                        ps.setNull(8, Types.INTEGER);

            int rows = ps.executeUpdate();
            if (rows > 0) {
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) p.setId(keys.getInt(1));
                return true;
            }
            return false;
        }
    }

    // ── GET ALL PRODUCTS (with supplier & warehouse names) ───────────────────
    public List<Product> getAllProducts() throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS supplier_name, w.name AS warehouse_name "
                   + "FROM products p "
                   + "LEFT JOIN suppliers s ON p.supplier_id = s.id "
                   + "LEFT JOIN warehouses w ON p.warehouse_id = w.id "
                   + "ORDER BY p.id";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── GET PRODUCT BY ID ────────────────────────────────────────────────────
    public Product getProductById(int id) throws SQLException {
        String sql = "SELECT p.*, s.name AS supplier_name, w.name AS warehouse_name "
                   + "FROM products p "
                   + "LEFT JOIN suppliers s ON p.supplier_id = s.id "
                   + "LEFT JOIN warehouses w ON p.warehouse_id = w.id "
                   + "WHERE p.id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? mapRow(rs) : null;
        }
    }

    // ── SEARCH BY NAME OR SKU ────────────────────────────────────────────────
    public List<Product> searchProducts(String keyword) throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS supplier_name, w.name AS warehouse_name "
                   + "FROM products p "
                   + "LEFT JOIN suppliers s ON p.supplier_id = s.id "
                   + "LEFT JOIN warehouses w ON p.warehouse_id = w.id "
                   + "WHERE p.name LIKE ? OR p.sku LIKE ? "
                   + "ORDER BY p.name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String kw = "%" + keyword + "%";
            ps.setString(1, kw);
            ps.setString(2, kw);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── SEARCH BY CATEGORY ───────────────────────────────────────────────────
    public List<Product> getProductsByCategory(String category) throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS supplier_name, w.name AS warehouse_name "
                   + "FROM products p "
                   + "LEFT JOIN suppliers s ON p.supplier_id = s.id "
                   + "LEFT JOIN warehouses w ON p.warehouse_id = w.id "
                   + "WHERE p.category = ? ORDER BY p.name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, category);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── LOW STOCK ALERT ──────────────────────────────────────────────────────
    public List<Product> getLowStockProducts() throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS supplier_name, w.name AS warehouse_name "
                   + "FROM products p "
                   + "LEFT JOIN suppliers s ON p.supplier_id = s.id "
                   + "LEFT JOIN warehouses w ON p.warehouse_id = w.id "
                   + "WHERE p.quantity <= p.reorder_level "
                   + "ORDER BY p.quantity ASC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── UPDATE PRODUCT DETAILS ───────────────────────────────────────────────
    public boolean updateProduct(Product p) throws SQLException {
        String sql = "UPDATE products SET name=?, sku=?, category=?, price=?, reorder_level=?, "
                   + "supplier_id=?, warehouse_id=? WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getSku());
            ps.setString(3, p.getCategory());
            ps.setDouble(4, p.getPrice());
            ps.setInt(5,    p.getReorderLevel());
            if (p.getSupplierId() > 0) ps.setInt(6, p.getSupplierId());
            else                       ps.setNull(6, Types.INTEGER);
            if (p.getWarehouseId() > 0) ps.setInt(7, p.getWarehouseId());
            else                        ps.setNull(7, Types.INTEGER);
            ps.setInt(8, p.getId());
            return ps.executeUpdate() > 0;
        }
    }

    // ── UPDATE STOCK QUANTITY ONLY ───────────────────────────────────────────
    public boolean updateStock(int productId, int newQty) throws SQLException {
        String sql = "UPDATE products SET quantity=? WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, newQty);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        }
    }

    // ── DELETE PRODUCT ───────────────────────────────────────────────────────
    public boolean deleteProduct(int id) throws SQLException {
        String sql = "DELETE FROM products WHERE id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ── STATS ────────────────────────────────────────────────────────────────
    public int getTotalProductCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM products";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getTotalStockUnits() throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM products";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double getTotalInventoryValue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(price * quantity), 0) FROM products";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    // ── ROW MAPPER ───────────────────────────────────────────────────────────
    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("sku"),
            rs.getString("category"),
            rs.getDouble("price"),
            rs.getInt("quantity"),
            rs.getInt("reorder_level"),
            rs.getInt("supplier_id"),
            rs.getInt("warehouse_id")
        );
        try { p.setSupplierName(rs.getString("supplier_name")); } catch (SQLException ignored) {}
        try { p.setWarehouseName(rs.getString("warehouse_name")); } catch (SQLException ignored) {}
        return p;
    }
}
