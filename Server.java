import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import dao.OrderDAO;
import dao.ProductDAO;
import dao.SupplierDAO;
import dao.WarehouseDAO;
import db.DBConnection;
import model.Order;
import model.Order.OrderType;
import model.Product;
import model.Supplier;
import model.Warehouse;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.*;

public class Server {

    static final ProductDAO   productDAO   = new ProductDAO();
    static final OrderDAO     orderDAO     = new OrderDAO();
    static final SupplierDAO  supplierDAO  = new SupplierDAO();
    static final WarehouseDAO warehouseDAO = new WarehouseDAO();

    public static void main(String[] args) throws Exception {
        // Test DB connection first
        try {
            DBConnection.getConnection();
            System.out.println("[OK] Connected to database: inventory_db");
        } catch (SQLException e) {
            System.out.println("[ERROR] DB connection failed: " + e.getMessage());
            System.out.println("Check your password in db/DBConnection.java");
            System.exit(1);
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Serve the UI
        server.createContext("/",          new UIHandler());

        // API endpoints
        server.createContext("/api/dashboard",   new DashboardHandler());
        server.createContext("/api/products",    new ProductsHandler());
        server.createContext("/api/orders",      new OrdersHandler());
        server.createContext("/api/suppliers",   new SuppliersHandler());
        server.createContext("/api/warehouses",  new WarehousesHandler());

        server.setExecutor(null);
        server.start();

        System.out.println("==========================================");
        System.out.println("  WareHouse Pro is running!");
        System.out.println("  Open your browser and go to:");
        System.out.println("  http://localhost:8080");
        System.out.println("==========================================");
    }

    // ── Serve index.html ─────────────────────────────────────────────────────
    static class UIHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            try {
                byte[] bytes = Files.readAllBytes(Paths.get("index.html"));
                ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                ex.sendResponseHeaders(200, bytes.length);
                ex.getResponseBody().write(bytes);
                ex.getResponseBody().close();
            } catch (IOException e) {
                String err = "index.html not found in the same folder as Server.java";
                ex.sendResponseHeaders(404, err.length());
                ex.getResponseBody().write(err.getBytes());
                ex.getResponseBody().close();
            }
        }
    }

    // ── Dashboard stats ───────────────────────────────────────────────────────
    static class DashboardHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            try {
                int totalProducts = productDAO.getTotalProductCount();
                int totalUnits    = productDAO.getTotalStockUnits();
                double invValue   = productDAO.getTotalInventoryValue();
                int totalOrders   = orderDAO.getTotalOrderCount();
                List<Product> lowStock    = productDAO.getLowStockProducts();
                List<Order>   recentOrds  = orderDAO.getRecentOrders(5);

                StringBuilder sb = new StringBuilder("{");
                sb.append("\"totalProducts\":").append(totalProducts).append(",");
                sb.append("\"totalUnits\":").append(totalUnits).append(",");
                sb.append("\"inventoryValue\":").append(String.format("%.2f", invValue)).append(",");
                sb.append("\"totalOrders\":").append(totalOrders).append(",");
                sb.append("\"lowStock\":").append(productsToJson(lowStock)).append(",");
                sb.append("\"recentOrders\":").append(ordersToJson(recentOrds));
                sb.append("}");

                sendJson(ex, 200, sb.toString());
            } catch (SQLException e) {
                sendJson(ex, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
    }

    // ── Products CRUD ─────────────────────────────────────────────────────────
    static class ProductsHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            String query  = ex.getRequestURI().getQuery();
            try {
                if (method.equals("GET")) {
                    String search = getParam(query, "search");
                    String cat    = getParam(query, "category");
                    List<Product> list;
                    if (search != null && !search.isEmpty())
                        list = productDAO.searchProducts(search);
                    else if (cat != null && !cat.isEmpty())
                        list = productDAO.getProductsByCategory(cat);
                    else
                        list = productDAO.getAllProducts();
                    sendJson(ex, 200, productsToJson(list));

                } else if (method.equals("POST")) {
                    Map<String, String> body = parseBody(ex);
                    Product p = new Product(
                        0,
                        body.getOrDefault("name", ""),
                        body.getOrDefault("sku", ""),
                        body.getOrDefault("category", "General"),
                        Double.parseDouble(body.getOrDefault("price", "0")),
                        Integer.parseInt(body.getOrDefault("quantity", "0")),
                        Integer.parseInt(body.getOrDefault("reorderLevel", "10")),
                        Integer.parseInt(body.getOrDefault("supplierId", "0")),
                        Integer.parseInt(body.getOrDefault("warehouseId", "0"))
                    );
                    boolean ok = productDAO.addProduct(p);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + ",\"id\":" + p.getId() + "}");

                } else if (method.equals("PUT")) {
                    Map<String, String> body = parseBody(ex);
                    String action = body.getOrDefault("action", "update");
                    int id = Integer.parseInt(body.getOrDefault("id", "0"));

                    if (action.equals("stock")) {
                        int qty = Integer.parseInt(body.getOrDefault("quantity", "0"));
                        boolean ok = productDAO.updateStock(id, qty);
                        sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + "}");
                    } else {
                        Product p = productDAO.getProductById(id);
                        if (p == null) { sendJson(ex, 404, "{\"error\":\"Not found\"}"); return; }
                        p.setName(body.getOrDefault("name", p.getName()));
                        p.setSku(body.getOrDefault("sku", p.getSku()));
                        p.setCategory(body.getOrDefault("category", p.getCategory()));
                        p.setPrice(Double.parseDouble(body.getOrDefault("price", String.valueOf(p.getPrice()))));
                        p.setReorderLevel(Integer.parseInt(body.getOrDefault("reorderLevel", String.valueOf(p.getReorderLevel()))));
                        boolean ok = productDAO.updateProduct(p);
                        sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + "}");
                    }

                } else if (method.equals("DELETE")) {
                    int id = Integer.parseInt(getParam(query, "id"));
                    boolean ok = productDAO.deleteProduct(id);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + "}");
                }
            } catch (SQLException e) {
                sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ── Orders CRUD ───────────────────────────────────────────────────────────
    static class OrdersHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            String query  = ex.getRequestURI().getQuery();
            try {
                if (method.equals("GET")) {
                    String type = getParam(query, "type");
                    String pid  = getParam(query, "productId");
                    List<Order> list;
                    if (type != null && !type.isEmpty())
                        list = orderDAO.getOrdersByType(OrderType.valueOf(type));
                    else if (pid != null && !pid.isEmpty())
                        list = orderDAO.getOrdersByProduct(Integer.parseInt(pid));
                    else
                        list = orderDAO.getAllOrders();
                    sendJson(ex, 200, ordersToJson(list));

                } else if (method.equals("POST")) {
                    Map<String, String> body = parseBody(ex);
                    int pid  = Integer.parseInt(body.getOrDefault("productId", "0"));
                    int qty  = Integer.parseInt(body.getOrDefault("quantity", "0"));
                    String t = body.getOrDefault("orderType", "IN");
                    String notes = body.getOrDefault("notes", "");
                    Order o = new Order(pid, qty, OrderType.valueOf(t), notes);
                    orderDAO.addOrder(o);
                    sendJson(ex, 200, "{\"success\":true,\"id\":" + o.getId() + "}");
                }
            } catch (SQLException e) {
                sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ── Suppliers CRUD ────────────────────────────────────────────────────────
    static class SuppliersHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            String query  = ex.getRequestURI().getQuery();
            try {
                if (method.equals("GET")) {
                    sendJson(ex, 200, suppliersToJson(supplierDAO.getAllSuppliers()));

                } else if (method.equals("POST")) {
                    Map<String, String> body = parseBody(ex);
                    Supplier s = new Supplier(0,
                        body.getOrDefault("name", ""),
                        body.getOrDefault("contact", ""),
                        body.getOrDefault("email", ""),
                        body.getOrDefault("phone", ""),
                        body.getOrDefault("address", "")
                    );
                    boolean ok = supplierDAO.addSupplier(s);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + ",\"id\":" + s.getId() + "}");

                } else if (method.equals("DELETE")) {
                    int id = Integer.parseInt(getParam(query, "id"));
                    boolean ok = supplierDAO.deleteSupplier(id);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + "}");
                }
            } catch (SQLException e) {
                sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ── Warehouses CRUD ───────────────────────────────────────────────────────
    static class WarehousesHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            String query  = ex.getRequestURI().getQuery();
            try {
                if (method.equals("GET")) {
                    sendJson(ex, 200, warehousesToJson(warehouseDAO.getAllWarehouses()));

                } else if (method.equals("POST")) {
                    Map<String, String> body = parseBody(ex);
                    Warehouse w = new Warehouse(0,
                        body.getOrDefault("name", ""),
                        body.getOrDefault("location", ""),
                        Integer.parseInt(body.getOrDefault("capacity", "0"))
                    );
                    boolean ok = warehouseDAO.addWarehouse(w);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + ",\"id\":" + w.getId() + "}");

                } else if (method.equals("DELETE")) {
                    int id = Integer.parseInt(getParam(query, "id"));
                    boolean ok = warehouseDAO.deleteWarehouse(id);
                    sendJson(ex, ok ? 200 : 500, "{\"success\":" + ok + "}");
                }
            } catch (SQLException e) {
                sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ── JSON builders ─────────────────────────────────────────────────────────
    static String productsToJson(List<Product> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Product p = list.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":").append(p.getId()).append(",")
              .append("\"name\":\"").append(escapeJson(p.getName())).append("\",")
              .append("\"sku\":\"").append(escapeJson(p.getSku())).append("\",")
              .append("\"category\":\"").append(escapeJson(p.getCategory())).append("\",")
              .append("\"price\":").append(p.getPrice()).append(",")
              .append("\"quantity\":").append(p.getQuantity()).append(",")
              .append("\"reorderLevel\":").append(p.getReorderLevel()).append(",")
              .append("\"supplierId\":").append(p.getSupplierId()).append(",")
              .append("\"warehouseId\":").append(p.getWarehouseId()).append(",")
              .append("\"supplierName\":\"").append(escapeJson(p.getSupplierName())).append("\",")
              .append("\"warehouseName\":\"").append(escapeJson(p.getWarehouseName())).append("\",")
              .append("\"stockStatus\":\"").append(p.getStockStatus()).append("\"")
              .append("}");
        }
        return sb.append("]").toString();
    }

    static String ordersToJson(List<Order> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Order o = list.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":").append(o.getId()).append(",")
              .append("\"productId\":").append(o.getProductId()).append(",")
              .append("\"productName\":\"").append(escapeJson(o.getProductName())).append("\",")
              .append("\"quantity\":").append(o.getQuantity()).append(",")
              .append("\"orderType\":\"").append(o.getOrderType()).append("\",")
              .append("\"notes\":\"").append(escapeJson(o.getNotes())).append("\",")
              .append("\"date\":\"").append(o.getFormattedDate()).append("\"")
              .append("}");
        }
        return sb.append("]").toString();
    }

    static String suppliersToJson(List<Supplier> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Supplier s = list.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":").append(s.getId()).append(",")
              .append("\"name\":\"").append(escapeJson(s.getName())).append("\",")
              .append("\"contact\":\"").append(escapeJson(s.getContact())).append("\",")
              .append("\"email\":\"").append(escapeJson(s.getEmail())).append("\",")
              .append("\"phone\":\"").append(escapeJson(s.getPhone())).append("\",")
              .append("\"address\":\"").append(escapeJson(s.getAddress())).append("\"")
              .append("}");
        }
        return sb.append("]").toString();
    }

    static String warehousesToJson(List<Warehouse> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Warehouse w = list.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":").append(w.getId()).append(",")
              .append("\"name\":\"").append(escapeJson(w.getName())).append("\",")
              .append("\"location\":\"").append(escapeJson(w.getLocation())).append("\",")
              .append("\"capacity\":").append(w.getCapacity()).append(",")
              .append("\"usedStock\":").append(w.getUsedStock()).append(",")
              .append("\"available\":").append(w.getAvailableSpace()).append(",")
              .append("\"usagePercent\":").append(String.format("%.1f", w.getUsagePercent()))
              .append("}");
        }
        return sb.append("]").toString();
    }

    // ── Utilities ─────────────────────────────────────────────────────────────
    static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if (ex.getRequestMethod().equals("OPTIONS")) {
            ex.sendResponseHeaders(204, -1);
            return;
        }
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(code, bytes.length);
        OutputStream os = ex.getResponseBody();
        os.write(bytes);
        os.close();
    }

    static Map<String, String> parseBody(HttpExchange ex) throws IOException {
        InputStream is = ex.getRequestBody();
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        if (body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2)
                map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    static String getParam(String query, String key) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key))
                try { return URLDecoder.decode(kv[1], StandardCharsets.UTF_8); }
                catch (Exception e) { return kv[1]; }
        }
        return null;
    }

    static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
