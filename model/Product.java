package model;

public class Product {

    private int    id;
    private String name;
    private String sku;
    private String category;
    private double price;
    private int    quantity;
    private int    reorderLevel;
    private int    supplierId;
    private int    warehouseId;
    private String supplierName;   // joined for display
    private String warehouseName;  // joined for display

    public Product(int id, String name, String sku, String category,
                   double price, int quantity, int reorderLevel,
                   int supplierId, int warehouseId) {
        this.id           = id;
        this.name         = name;
        this.sku          = sku;
        this.category     = category;
        this.price        = price;
        this.quantity     = quantity;
        this.reorderLevel = reorderLevel;
        this.supplierId   = supplierId;
        this.warehouseId  = warehouseId;
    }

    // Getters
    public int    getId()            { return id; }
    public String getName()          { return name; }
    public String getSku()           { return sku; }
    public String getCategory()      { return category; }
    public double getPrice()         { return price; }
    public int    getQuantity()      { return quantity; }
    public int    getReorderLevel()  { return reorderLevel; }
    public int    getSupplierId()    { return supplierId; }
    public int    getWarehouseId()   { return warehouseId; }
    public String getSupplierName()  { return supplierName != null ? supplierName : "—"; }
    public String getWarehouseName() { return warehouseName != null ? warehouseName : "—"; }

    // Setters
    public void setId(int id)                    { this.id = id; }
    public void setName(String name)             { this.name = name; }
    public void setSku(String sku)               { this.sku = sku; }
    public void setCategory(String category)     { this.category = category; }
    public void setPrice(double price)           { this.price = price; }
    public void setQuantity(int quantity)        { this.quantity = quantity; }
    public void setReorderLevel(int level)       { this.reorderLevel = level; }
    public void setSupplierId(int id)            { this.supplierId = id; }
    public void setWarehouseId(int id)           { this.warehouseId = id; }
    public void setSupplierName(String name)     { this.supplierName = name; }
    public void setWarehouseName(String name)    { this.warehouseName = name; }

    public String getStockStatus() {
        if (quantity == 0)              return "Out of stock";
        if (quantity <= reorderLevel)   return "Low stock";
        return "In stock";
    }

    public double getTotalValue() {
        return price * quantity;
    }
}
