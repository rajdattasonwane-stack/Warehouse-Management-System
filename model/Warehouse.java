package model;

public class Warehouse {

    private int    id;
    private String name;
    private String location;
    private int    capacity;
    private int    usedStock;   // computed from products table

    public Warehouse(int id, String name, String location, int capacity, int usedStock) {
        this.id        = id;
        this.name      = name;
        this.location  = location;
        this.capacity  = capacity;
        this.usedStock = usedStock;
    }

    public Warehouse(int id, String name, String location, int capacity) {
        this(id, name, location, capacity, 0);
    }

    // Getters
    public int    getId()        { return id; }
    public String getName()      { return name; }
    public String getLocation()  { return location != null ? location : "—"; }
    public int    getCapacity()  { return capacity; }
    public int    getUsedStock() { return usedStock; }

    // Setters
    public void setId(int id)             { this.id = id; }
    public void setName(String name)      { this.name = name; }
    public void setLocation(String loc)   { this.location = loc; }
    public void setCapacity(int cap)      { this.capacity = cap; }
    public void setUsedStock(int used)    { this.usedStock = used; }

    public int    getAvailableSpace()  { return capacity - usedStock; }
    public double getUsagePercent()    { return capacity == 0 ? 0 : (usedStock * 100.0) / capacity; }
}
