package model;

import java.sql.Timestamp;

public class Order {

    public enum OrderType { IN, OUT }

    private int       id;
    private int       productId;
    private String    productName;
    private int       quantity;
    private OrderType orderType;
    private String    notes;
    private Timestamp orderDate;

    public Order(int id, int productId, String productName,
                 int quantity, OrderType orderType,
                 String notes, Timestamp orderDate) {
        this.id          = id;
        this.productId   = productId;
        this.productName = productName;
        this.quantity    = quantity;
        this.orderType   = orderType;
        this.notes       = notes;
        this.orderDate   = orderDate;
    }

    // Add this inside Order.java, after the full constructor
public Order(int productId, int quantity, OrderType orderType, String notes) {
    this(0, productId, "", quantity, orderType, notes, null);
}

    // Getters
    public int       getId()          { return id; }
    public int       getProductId()   { return productId; }
    public String    getProductName() { return productName != null ? productName : "—"; }
    public int       getQuantity()    { return quantity; }
    public OrderType getOrderType()   { return orderType; }
    public String    getNotes()       { return notes != null && !notes.isEmpty() ? notes : "—"; }
    public Timestamp getOrderDate()   { return orderDate; }

    // Setters
    public void setId(int id)                  { this.id = id; }
    public void setProductId(int pid)          { this.productId = pid; }
    public void setProductName(String name)    { this.productName = name; }
    public void setQuantity(int qty)           { this.quantity = qty; }
    public void setOrderType(OrderType type)   { this.orderType = type; }
    public void setNotes(String notes)         { this.notes = notes; }
    public void setOrderDate(Timestamp date)   { this.orderDate = date; }

    public String getFormattedDate() {
        if (orderDate == null) return "—";
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd-MMM-yyyy HH:mm");
        return sdf.format(orderDate);
    }
}
