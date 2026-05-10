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

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {

    static final Scanner sc          = new Scanner(System.in);
    static final ProductDAO   productDAO   = new ProductDAO();
    static final OrderDAO     orderDAO     = new OrderDAO();
    static final SupplierDAO  supplierDAO  = new SupplierDAO();
    static final WarehouseDAO warehouseDAO = new WarehouseDAO();

    // ── ANSI COLOURS ─────────────────────────────────────────────────────────
    static final String RESET  = "\u001B[0m";
    static final String BOLD   = "\u001B[1m";
    static final String CYAN   = "\u001B[36m";
    static final String GREEN  = "\u001B[32m";
    static final String RED    = "\u001B[31m";
    static final String YELLOW = "\u001B[33m";
    static final String BLUE   = "\u001B[34m";
    static final String WHITE  = "\u001B[37m";
    static final String BG_BLUE  = "\u001B[44m";
    static final String BG_GREEN = "\u001B[42m";

    // ════════════════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        clearScreen();
        printBanner();
        testConnection();

        while (true) {
            printMainMenu();
            int choice = readInt("Choose module: ");
            switch (choice) {
                case 1 -> dashboardMenu();
                case 2 -> productMenu();
                case 3 -> orderMenu();
                case 4 -> supplierMenu();
                case 5 -> warehouseMenu();
                case 6 -> reportsMenu();
                case 0 -> {
                    DBConnection.closeConnection();
                    printSuccess("Session closed. Goodbye!");
                    return;
                }
                default -> printError("Invalid option. Please try again.");
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  MAIN MENU
    // ════════════════════════════════════════════════════════════════════════
    static void printMainMenu() {
        System.out.println();
        printLine('═', 52);
        System.out.println(BOLD + CYAN + "  WareHouse Pro  —  Inventory Management System" + RESET);
        printLine('═', 52);
        System.out.println("  " + CYAN + "[1]" + RESET + "  Dashboard       (summary & alerts)");
        System.out.println("  " + CYAN + "[2]" + RESET + "  Products         (add/edit/delete/search)");
        System.out.println("  " + CYAN + "[3]" + RESET + "  Orders           (stock IN / OUT)");
        System.out.println("  " + CYAN + "[4]" + RESET + "  Suppliers        (manage suppliers)");
        System.out.println("  " + CYAN + "[5]" + RESET + "  Warehouses       (manage warehouses)");
        System.out.println("  " + CYAN + "[6]" + RESET + "  Reports          (analytics & stats)");
        System.out.println("  " + RED  + "[0]" + RESET + "  Exit");
        printLine('─', 52);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  DASHBOARD
    // ════════════════════════════════════════════════════════════════════════
    static void dashboardMenu() {
        try {
            clearScreen();
            printHeader("DASHBOARD");

            int totalProducts  = productDAO.getTotalProductCount();
            int totalUnits     = productDAO.getTotalStockUnits();
            int lowStockCount  = productDAO.getLowStockProducts().size();
            int totalOrders    = orderDAO.getTotalOrderCount();
            double invValue    = productDAO.getTotalInventoryValue();

            System.out.println();
            System.out.println(BOLD + "  ┌─────────────────────┬──────────────────────┐" + RESET);
            System.out.printf( BOLD + "  │ %-20s│ %-20s │%n" + RESET,
                " Total Products", " Total Stock Units");
            System.out.printf( "  │ " + GREEN + BOLD + "%-20s" + RESET + "│ " + GREEN + BOLD + "%-20s" + RESET + " │%n",
                " " + totalProducts, " " + String.format("%,d", totalUnits));
            System.out.println(BOLD + "  ├─────────────────────┼──────────────────────┤" + RESET);
            System.out.printf( BOLD + "  │ %-20s│ %-20s │%n" + RESET,
                " Low Stock Alerts", " Total Orders");
            System.out.printf( "  │ " + RED + BOLD + "%-20s" + RESET + "│ " + YELLOW + BOLD + "%-20s" + RESET + " │%n",
                " " + lowStockCount, " " + totalOrders);
            System.out.println(BOLD + "  └─────────────────────┴──────────────────────┘" + RESET);

            System.out.printf("%n  " + BOLD + "Inventory Value: " + GREEN + "₹%,.2f%n" + RESET, invValue);

            // Low stock alerts
            List<Product> lowStock = productDAO.getLowStockProducts();
            System.out.println();
            printSubHeader("Low Stock Alerts");
            if (lowStock.isEmpty()) {
                printSuccess("All stock levels are healthy.");
            } else {
                printTableHeader(new int[]{6,22,12,8,10}, new String[]{"ID","Product","SKU","Qty","Reorder At"});
                for (Product p : lowStock) {
                    String qty = p.getQuantity() == 0 ? RED + "0" + RESET : YELLOW + p.getQuantity() + RESET;
                    System.out.printf("  %-6d %-22s %-12s %-17s %-10d%n",
                        p.getId(), p.getName(), p.getSku(), qty, p.getReorderLevel());
                }
            }

            // Recent 5 orders
            System.out.println();
            printSubHeader("Recent Stock Movements");
            List<Order> recent = orderDAO.getRecentOrders(5);
            if (recent.isEmpty()) {
                System.out.println("  No orders recorded yet.");
            } else {
                printTableHeader(new int[]{6,22,6,8,24}, new String[]{"ID","Product","Type","Qty","Date"});
                for (Order o : recent) {
                    String type = o.getOrderType() == OrderType.IN
                        ? GREEN + "IN " + RESET : RED + "OUT" + RESET;
                    System.out.printf("  %-6d %-22s %-14s %-8d %-24s%n",
                        o.getId(), o.getProductName(), type, o.getQuantity(), o.getFormattedDate());
                }
            }

            pressEnter();
        } catch (SQLException e) {
            printError("Dashboard error: " + e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PRODUCTS MENU
    // ════════════════════════════════════════════════════════════════════════
    static void productMenu() {
        while (true) {
            printHeader("PRODUCTS");
            System.out.println("  " + CYAN + "[1]" + RESET + "  View all products");
            System.out.println("  " + CYAN + "[2]" + RESET + "  Add new product");
            System.out.println("  " + CYAN + "[3]" + RESET + "  Edit product details");
            System.out.println("  " + CYAN + "[4]" + RESET + "  Update stock quantity");
            System.out.println("  " + CYAN + "[5]" + RESET + "  Search by name or SKU");
            System.out.println("  " + CYAN + "[6]" + RESET + "  Filter by category");
            System.out.println("  " + CYAN + "[7]" + RESET + "  Low stock alerts");
            System.out.println("  " + CYAN + "[8]" + RESET + "  Delete product");
            System.out.println("  " + RED  + "[0]" + RESET + "  Back to main menu");
            printLine('─', 52);

            int ch = readInt("Choose: ");
            switch (ch) {
                case 1 -> viewAllProducts();
                case 2 -> addProduct();
                case 3 -> editProduct();
                case 4 -> updateStock();
                case 5 -> searchProducts();
                case 6 -> filterByCategory();
                case 7 -> viewLowStock();
                case 8 -> deleteProduct();
                case 0 -> { return; }
                default -> printError("Invalid option.");
            }
        }
    }

    static void viewAllProducts() {
        try {
            printSubHeader("All Products");
            List<Product> list = productDAO.getAllProducts();
            if (list.isEmpty()) { System.out.println("  No products found."); pressEnter(); return; }
            printProductTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void addProduct() {
        try {
            printSubHeader("Add New Product");
            String name     = readString("Product name    : ");
            String sku      = readString("SKU             : ");
            String category = readString("Category        : ");
            double price    = readDouble("Price (₹)       : ");
            int    qty      = readInt   ("Quantity        : ");
            int    reorder  = readInt   ("Reorder level   : ");

            printSupplierList();
            int sid = readInt("Supplier ID (0 = none): ");

            printWarehouseList();
            int wid = readInt("Warehouse ID (0 = none): ");

            Product p = new Product(0, name, sku, category, price, qty, reorder, sid, wid);
            if (productDAO.addProduct(p)) {
                printSuccess("Product '" + name + "' added with ID " + p.getId() + ".");
            } else {
                printError("Failed to add product.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void editProduct() {
        try {
            printSubHeader("Edit Product");
            int id = readInt("Enter product ID: ");
            Product p = productDAO.getProductById(id);
            if (p == null) { printError("Product not found."); pressEnter(); return; }

            System.out.println("  Leave blank to keep current value.");
            String name     = readStringOpt("Name     [" + p.getName() + "]: ");
            String sku      = readStringOpt("SKU      [" + p.getSku()  + "]: ");
            String category = readStringOpt("Category [" + p.getCategory() + "]: ");
            String priceStr = readStringOpt("Price    [" + p.getPrice() + "]: ");
            String reStr    = readStringOpt("Reorder  [" + p.getReorderLevel() + "]: ");

            if (!name.isEmpty())     p.setName(name);
            if (!sku.isEmpty())      p.setSku(sku);
            if (!category.isEmpty()) p.setCategory(category);
            if (!priceStr.isEmpty()) p.setPrice(Double.parseDouble(priceStr));
            if (!reStr.isEmpty())    p.setReorderLevel(Integer.parseInt(reStr));

            if (productDAO.updateProduct(p)) {
                printSuccess("Product updated successfully.");
            } else {
                printError("Update failed.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void updateStock() {
        try {
            printSubHeader("Update Stock Quantity");
            int id = readInt("Enter product ID: ");
            Product p = productDAO.getProductById(id);
            if (p == null) { printError("Product not found."); pressEnter(); return; }

            System.out.println("  Product : " + p.getName());
            System.out.println("  Current stock: " + YELLOW + p.getQuantity() + RESET);
            int newQty = readInt("New quantity: ");

            if (productDAO.updateStock(id, newQty)) {
                printSuccess("Stock updated → " + newQty + " units.");
            } else {
                printError("Update failed.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void searchProducts() {
        try {
            printSubHeader("Search Products");
            String keyword = readString("Enter name or SKU keyword: ");
            List<Product> list = productDAO.searchProducts(keyword);
            if (list.isEmpty()) { System.out.println("  No results found."); }
            else printProductTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void filterByCategory() {
        try {
            printSubHeader("Filter by Category");
            String cat = readString("Enter category name: ");
            List<Product> list = productDAO.getProductsByCategory(cat);
            if (list.isEmpty()) { System.out.println("  No products in this category."); }
            else printProductTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void viewLowStock() {
        try {
            printSubHeader("Low Stock Alerts");
            List<Product> list = productDAO.getLowStockProducts();
            if (list.isEmpty()) { printSuccess("All stock levels are healthy!"); }
            else printProductTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void deleteProduct() {
        try {
            printSubHeader("Delete Product");
            int id = readInt("Enter product ID to delete: ");
            Product p = productDAO.getProductById(id);
            if (p == null) { printError("Product not found."); pressEnter(); return; }

            System.out.println("  " + RED + "You are about to delete: " + p.getName() + RESET);
            String confirm = readString("Type YES to confirm: ");
            if (confirm.equalsIgnoreCase("YES")) {
                if (productDAO.deleteProduct(id)) printSuccess("Product deleted.");
                else                              printError("Delete failed.");
            } else {
                System.out.println("  Cancelled.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  ORDERS MENU
    // ════════════════════════════════════════════════════════════════════════
    static void orderMenu() {
        while (true) {
            printHeader("ORDERS — STOCK MOVEMENTS");
            System.out.println("  " + CYAN + "[1]" + RESET + "  View all orders");
            System.out.println("  " + CYAN + "[2]" + RESET + "  New order (Stock IN / OUT)");
            System.out.println("  " + CYAN + "[3]" + RESET + "  View IN orders only");
            System.out.println("  " + CYAN + "[4]" + RESET + "  View OUT orders only");
            System.out.println("  " + CYAN + "[5]" + RESET + "  View orders for a product");
            System.out.println("  " + RED  + "[0]" + RESET + "  Back to main menu");
            printLine('─', 52);

            int ch = readInt("Choose: ");
            switch (ch) {
                case 1 -> viewAllOrders();
                case 2 -> addOrder();
                case 3 -> viewOrdersByType(OrderType.IN);
                case 4 -> viewOrdersByType(OrderType.OUT);
                case 5 -> viewOrdersByProduct();
                case 0 -> { return; }
                default -> printError("Invalid option.");
            }
        }
    }

    static void viewAllOrders() {
        try {
            printSubHeader("All Stock Movements");
            List<Order> list = orderDAO.getAllOrders();
            if (list.isEmpty()) { System.out.println("  No orders recorded."); pressEnter(); return; }
            printOrderTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void addOrder() {
        try {
            printSubHeader("New Stock Order");

            List<Product> products = productDAO.getAllProducts();
            if (products.isEmpty()) { printError("No products available. Add a product first."); pressEnter(); return; }

            printProductTableCompact(products);
            int pid = readInt("Enter product ID: ");
            Product p = productDAO.getProductById(pid);
            if (p == null) { printError("Product not found."); pressEnter(); return; }

            System.out.println("  Selected : " + BOLD + p.getName() + RESET + " | Current stock: " + YELLOW + p.getQuantity() + RESET);
            System.out.println("  " + GREEN + "[1] IN  — Receive stock" + RESET);
            System.out.println("  " + RED   + "[2] OUT — Dispatch stock" + RESET);
            int typeChoice = readInt("Order type: ");
            OrderType type = (typeChoice == 1) ? OrderType.IN : OrderType.OUT;

            int qty = readInt("Quantity: ");
            String notes = readString("Notes (optional): ");

            Order o = new Order(pid, qty, type, notes);
            orderDAO.addOrder(o);
            printSuccess("Order #" + o.getId() + " recorded. " + type + " " + qty + " units of '" + p.getName() + "'.");
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void viewOrdersByType(OrderType type) {
        try {
            printSubHeader("Orders — " + type.name() + " only");
            List<Order> list = orderDAO.getOrdersByType(type);
            if (list.isEmpty()) { System.out.println("  No " + type.name() + " orders found."); pressEnter(); return; }
            printOrderTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void viewOrdersByProduct() {
        try {
            printSubHeader("Orders by Product");
            int pid = readInt("Enter product ID: ");
            List<Order> list = orderDAO.getOrdersByProduct(pid);
            if (list.isEmpty()) { System.out.println("  No orders found for this product."); pressEnter(); return; }
            printOrderTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  SUPPLIERS MENU
    // ════════════════════════════════════════════════════════════════════════
    static void supplierMenu() {
        while (true) {
            printHeader("SUPPLIERS");
            System.out.println("  " + CYAN + "[1]" + RESET + "  View all suppliers");
            System.out.println("  " + CYAN + "[2]" + RESET + "  Add new supplier");
            System.out.println("  " + CYAN + "[3]" + RESET + "  Edit supplier");
            System.out.println("  " + CYAN + "[4]" + RESET + "  Delete supplier");
            System.out.println("  " + RED  + "[0]" + RESET + "  Back to main menu");
            printLine('─', 52);

            int ch = readInt("Choose: ");
            switch (ch) {
                case 1 -> viewAllSuppliers();
                case 2 -> addSupplier();
                case 3 -> editSupplier();
                case 4 -> deleteSupplier();
                case 0 -> { return; }
                default -> printError("Invalid option.");
            }
        }
    }

    static void viewAllSuppliers() {
        try {
            printSubHeader("All Suppliers");
            List<Supplier> list = supplierDAO.getAllSuppliers();
            if (list.isEmpty()) { System.out.println("  No suppliers found."); pressEnter(); return; }
            printSupplierTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void addSupplier() {
        try {
            printSubHeader("Add New Supplier");
            String name    = readString("Company name   : ");
            String contact = readString("Contact person : ");
            String email   = readString("Email          : ");
            String phone   = readString("Phone          : ");
            String address = readString("City / Address : ");

            Supplier s = new Supplier(0, name, contact, email, phone, address);
            if (supplierDAO.addSupplier(s)) {
                printSuccess("Supplier '" + name + "' added with ID " + s.getId() + ".");
            } else {
                printError("Failed to add supplier.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void editSupplier() {
        try {
            printSubHeader("Edit Supplier");
            int id = readInt("Enter supplier ID: ");
            Supplier s = supplierDAO.getSupplierById(id);
            if (s == null) { printError("Supplier not found."); pressEnter(); return; }

            System.out.println("  Leave blank to keep current value.");
            String name    = readStringOpt("Name    [" + s.getName()    + "]: ");
            String contact = readStringOpt("Contact [" + s.getContact() + "]: ");
            String email   = readStringOpt("Email   [" + s.getEmail()   + "]: ");
            String phone   = readStringOpt("Phone   [" + s.getPhone()   + "]: ");
            String addr    = readStringOpt("Address [" + s.getAddress() + "]: ");

            if (!name.isEmpty())    s.setName(name);
            if (!contact.isEmpty()) s.setContact(contact);
            if (!email.isEmpty())   s.setEmail(email);
            if (!phone.isEmpty())   s.setPhone(phone);
            if (!addr.isEmpty())    s.setAddress(addr);

            if (supplierDAO.updateSupplier(s)) printSuccess("Supplier updated.");
            else                               printError("Update failed.");
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void deleteSupplier() {
        try {
            printSubHeader("Delete Supplier");
            int id = readInt("Enter supplier ID: ");
            Supplier s = supplierDAO.getSupplierById(id);
            if (s == null) { printError("Supplier not found."); pressEnter(); return; }

            System.out.println("  " + RED + "Deleting: " + s.getName() + RESET);
            String confirm = readString("Type YES to confirm: ");
            if (confirm.equalsIgnoreCase("YES")) {
                if (supplierDAO.deleteSupplier(id)) printSuccess("Supplier deleted.");
                else                                printError("Delete failed.");
            } else {
                System.out.println("  Cancelled.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  WAREHOUSES MENU
    // ════════════════════════════════════════════════════════════════════════
    static void warehouseMenu() {
        while (true) {
            printHeader("WAREHOUSES");
            System.out.println("  " + CYAN + "[1]" + RESET + "  View all warehouses");
            System.out.println("  " + CYAN + "[2]" + RESET + "  Add new warehouse");
            System.out.println("  " + CYAN + "[3]" + RESET + "  Edit warehouse");
            System.out.println("  " + CYAN + "[4]" + RESET + "  Delete warehouse");
            System.out.println("  " + RED  + "[0]" + RESET + "  Back to main menu");
            printLine('─', 52);

            int ch = readInt("Choose: ");
            switch (ch) {
                case 1 -> viewAllWarehouses();
                case 2 -> addWarehouse();
                case 3 -> editWarehouse();
                case 4 -> deleteWarehouse();
                case 0 -> { return; }
                default -> printError("Invalid option.");
            }
        }
    }

    static void viewAllWarehouses() {
        try {
            printSubHeader("All Warehouses");
            List<Warehouse> list = warehouseDAO.getAllWarehouses();
            if (list.isEmpty()) { System.out.println("  No warehouses found."); pressEnter(); return; }
            printWarehouseTable(list);
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void addWarehouse() {
        try {
            printSubHeader("Add New Warehouse");
            String name     = readString("Warehouse name  : ");
            String location = readString("Location        : ");
            int    capacity = readInt   ("Capacity (units): ");

            Warehouse w = new Warehouse(0, name, location, capacity);
            if (warehouseDAO.addWarehouse(w)) {
                printSuccess("Warehouse '" + name + "' added with ID " + w.getId() + ".");
            } else {
                printError("Failed to add warehouse.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void editWarehouse() {
        try {
            printSubHeader("Edit Warehouse");
            int id = readInt("Enter warehouse ID: ");
            Warehouse w = warehouseDAO.getWarehouseById(id);
            if (w == null) { printError("Warehouse not found."); pressEnter(); return; }

            System.out.println("  Leave blank to keep current value.");
            String name  = readStringOpt("Name     [" + w.getName()     + "]: ");
            String loc   = readStringOpt("Location [" + w.getLocation() + "]: ");
            String capS  = readStringOpt("Capacity [" + w.getCapacity() + "]: ");

            if (!name.isEmpty()) w.setName(name);
            if (!loc.isEmpty())  w.setLocation(loc);
            if (!capS.isEmpty()) w.setCapacity(Integer.parseInt(capS));

            if (warehouseDAO.updateWarehouse(w)) printSuccess("Warehouse updated.");
            else                                 printError("Update failed.");
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    static void deleteWarehouse() {
        try {
            printSubHeader("Delete Warehouse");
            int id = readInt("Enter warehouse ID: ");
            Warehouse w = warehouseDAO.getWarehouseById(id);
            if (w == null) { printError("Warehouse not found."); pressEnter(); return; }

            System.out.println("  " + RED + "Deleting: " + w.getName() + RESET);
            String confirm = readString("Type YES to confirm: ");
            if (confirm.equalsIgnoreCase("YES")) {
                if (warehouseDAO.deleteWarehouse(id)) printSuccess("Warehouse deleted.");
                else                                  printError("Delete failed.");
            } else {
                System.out.println("  Cancelled.");
            }
            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  REPORTS MENU
    // ════════════════════════════════════════════════════════════════════════
    static void reportsMenu() {
        try {
            clearScreen();
            printHeader("REPORTS & ANALYTICS");

            double invValue = productDAO.getTotalInventoryValue();
            int totalIn     = orderDAO.getTotalUnitsByType(OrderType.IN);
            int totalOut    = orderDAO.getTotalUnitsByType(OrderType.OUT);
            int supCount    = supplierDAO.getSupplierCount();

            System.out.println();
            System.out.printf("  " + BOLD + "Inventory Value  : " + GREEN  + "₹%,.2f%n" + RESET, invValue);
            System.out.printf("  " + BOLD + "Total Stock IN   : " + GREEN  + "%,d units%n" + RESET, totalIn);
            System.out.printf("  " + BOLD + "Total Stock OUT  : " + RED    + "%,d units%n" + RESET, totalOut);
            System.out.printf("  " + BOLD + "Active Suppliers : " + YELLOW + "%d%n"  + RESET, supCount);

            // Stock by category (bar chart)
            System.out.println();
            printSubHeader("Stock by Category");
            List<Product> allP = productDAO.getAllProducts();
            java.util.Map<String, Integer> catMap = new java.util.LinkedHashMap<>();
            for (Product p : allP)
                catMap.merge(p.getCategory(), p.getQuantity(), Integer::sum);

            int maxVal = catMap.values().stream().mapToInt(i -> i).max().orElse(1);
            for (java.util.Map.Entry<String, Integer> e : catMap.entrySet()) {
                int barLen = (int) ((e.getValue() / (double) maxVal) * 30);
                String bar = BLUE + "█".repeat(barLen) + RESET;
                System.out.printf("  %-16s %s  %d%n", e.getKey(), bar, e.getValue());
            }

            // Warehouse capacity
            System.out.println();
            printSubHeader("Warehouse Capacity Usage");
            List<Warehouse> whs = warehouseDAO.getAllWarehouses();
            for (Warehouse w : whs) {
                int pct    = w.getCapacity() == 0 ? 0 : (int)(w.getUsedStock() * 100.0 / w.getCapacity());
                int barLen = pct * 30 / 100;
                String color  = pct > 80 ? RED : GREEN;
                String bar    = color + "█".repeat(barLen) + RESET;
                String spacer = " ".repeat(30 - barLen);
                System.out.printf("  %-22s [%s%s] %3d%% (%,d / %,d)%n",
                    w.getName(), bar, spacer, pct, w.getUsedStock(), w.getCapacity());
            }

            pressEnter();
        } catch (SQLException e) { printError(e.getMessage()); }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  TABLE PRINTERS
    // ════════════════════════════════════════════════════════════════════════
    static void printProductTable(List<Product> list) {
        System.out.println();
        System.out.printf("  %-4s %-20s %-12s %-12s %8s %6s  %-10s  %-14s%n",
            "ID","Name","SKU","Category","Price","Qty","Status","Warehouse");
        printLine('-', 100);
        for (Product p : list) {
            String status;
            if      (p.getQuantity() == 0)              status = RED    + "Out of stock" + RESET;
            else if (p.getQuantity() <= p.getReorderLevel()) status = YELLOW + "Low stock   " + RESET;
            else                                         status = GREEN  + "In stock    " + RESET;

            System.out.printf("  %-4d %-20s %-12s %-12s %8.2f %6d  %-22s  %-14s%n",
                p.getId(), p.getName(), p.getSku(), p.getCategory(),
                p.getPrice(), p.getQuantity(), status, p.getWarehouseName());
        }
        printLine('-', 100);
    }

    static void printProductTableCompact(List<Product> list) {
        System.out.println();
        System.out.printf("  %-4s %-22s %-12s %6s%n","ID","Name","SKU","Qty");
        printLine('-', 50);
        for (Product p : list)
            System.out.printf("  %-4d %-22s %-12s %6d%n", p.getId(), p.getName(), p.getSku(), p.getQuantity());
        printLine('-', 50);
    }

    static void printOrderTable(List<Order> list) {
        System.out.println();
        System.out.printf("  %-4s %-22s %-5s %6s  %-24s  %-20s%n",
            "ID","Product","Type","Qty","Date","Notes");
        printLine('-', 90);
        for (Order o : list) {
            String type = o.getOrderType() == OrderType.IN
                ? GREEN + "IN " + RESET : RED + "OUT" + RESET;
            System.out.printf("  %-4d %-22s %-13s %6d  %-24s  %-20s%n",
                o.getId(), o.getProductName(), type, o.getQuantity(),
                o.getFormattedDate(), o.getNotes());
        }
        printLine('-', 90);
    }

    static void printSupplierTable(List<Supplier> list) {
        System.out.println();
        System.out.printf("  %-4s %-22s %-16s %-28s %-16s%n",
            "ID","Name","Contact","Email","Phone");
        printLine('-', 92);
        for (Supplier s : list)
            System.out.printf("  %-4d %-22s %-16s %-28s %-16s%n",
                s.getId(), s.getName(), s.getContact(), s.getEmail(), s.getPhone());
        printLine('-', 92);
    }

    static void printWarehouseTable(List<Warehouse> list) {
        System.out.println();
        System.out.printf("  %-4s %-24s %-26s %10s %8s %10s%n",
            "ID","Name","Location","Capacity","Used","Available");
        printLine('-', 88);
        for (Warehouse w : list) {
            int pct = w.getCapacity() == 0 ? 0 : (int)(w.getUsedStock() * 100.0 / w.getCapacity());
            String pctColor = pct > 80 ? RED : pct > 50 ? YELLOW : GREEN;
            System.out.printf("  %-4d %-24s %-26s %10d %8d  " + pctColor + "%9d (%d%%)" + RESET + "%n",
                w.getId(), w.getName(), w.getLocation(),
                w.getCapacity(), w.getUsedStock(), w.getAvailableSpace(), pct);
        }
        printLine('-', 88);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  HELPER PRINTERS
    // ════════════════════════════════════════════════════════════════════════
    static void printBanner() {
        System.out.println(BOLD + CYAN);
        System.out.println("  ╔══════════════════════════════════════════════╗");
        System.out.println("  ║        WareHouse Pro — JDBC Edition          ║");
        System.out.println("  ║      Inventory & Warehouse Management        ║");
        System.out.println("  ╚══════════════════════════════════════════════╝");
        System.out.println(RESET);
    }

    static void printHeader(String title) {
        System.out.println();
        printLine('═', 52);
        System.out.println(BOLD + "  " + title + RESET);
        printLine('═', 52);
    }

    static void printSubHeader(String title) {
        System.out.println();
        System.out.println("  " + BOLD + CYAN + "── " + title + " ──" + RESET);
    }

    static void printTableHeader(int[] widths, String[] cols) {
        System.out.println();
        StringBuilder sb = new StringBuilder("  ");
        for (int i = 0; i < cols.length; i++)
            sb.append(String.format(BOLD + "%-" + widths[i] + "s  " + RESET, cols[i]));
        System.out.println(sb);
        printLine('-', 80);
    }

    static void printSuccess(String msg) {
        System.out.println("\n  " + GREEN + "✔  " + msg + RESET);
    }

    static void printError(String msg) {
        System.out.println("\n  " + RED + "✖  " + msg + RESET);
    }

    static void printLine(char c, int len) {
        System.out.println("  " + String.valueOf(c).repeat(len));
    }

    static void pressEnter() {
        System.out.print("\n  Press ENTER to continue...");
        sc.nextLine();
    }

    static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  INPUT HELPERS
    // ════════════════════════════════════════════════════════════════════════
    static String readString(String prompt) {
        System.out.print("  " + prompt);
        return sc.nextLine().trim();
    }

    static String readStringOpt(String prompt) {
        System.out.print("  " + prompt);
        return sc.nextLine().trim();
    }

    static int readInt(String prompt) {
        while (true) {
            System.out.print("  " + prompt);
            try {
                int v = Integer.parseInt(sc.nextLine().trim());
                return v;
            } catch (NumberFormatException e) {
                printError("Please enter a valid number.");
            }
        }
    }

    static double readDouble(String prompt) {
        while (true) {
            System.out.print("  " + prompt);
            try {
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                printError("Please enter a valid number.");
            }
        }
    }

    static void testConnection() {
        try {
            DBConnection.getConnection();
            printSuccess("Connected to database — inventory_db");
        } catch (SQLException e) {
            printError("Database connection failed: " + e.getMessage());
            System.out.println("  Check your credentials in DBConnection.java and ensure MySQL is running.");
            System.exit(1);
        }
    }

    static void printSupplierList() {
        try {
            List<Supplier> list = supplierDAO.getAllSuppliers();
            if (list.isEmpty()) { System.out.println("  (No suppliers available)"); return; }
            System.out.println("  Available suppliers:");
            for (Supplier s : list)
                System.out.printf("    [%d] %s%n", s.getId(), s.getName());
        } catch (SQLException ignored) {}
    }

    static void printWarehouseList() {
        try {
            List<Warehouse> list = warehouseDAO.getAllWarehouses();
            if (list.isEmpty()) { System.out.println("  (No warehouses available)"); return; }
            System.out.println("  Available warehouses:");
            for (Warehouse w : list)
                System.out.printf("    [%d] %s (%s)%n", w.getId(), w.getName(), w.getLocation());
        } catch (SQLException ignored) {}
    }
}
