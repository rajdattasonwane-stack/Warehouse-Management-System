package model;

public class Supplier {

    private int    id;
    private String name;
    private String contact;
    private String email;
    private String phone;
    private String address;

    public Supplier(int id, String name, String contact,
                    String email, String phone, String address) {
        this.id      = id;
        this.name    = name;
        this.contact = contact;
        this.email   = email;
        this.phone   = phone;
        this.address = address;
    }

    // Getters
    public int    getId()      { return id; }
    public String getName()    { return name; }
    public String getContact() { return contact != null ? contact : "—"; }
    public String getEmail()   { return email   != null ? email   : "—"; }
    public String getPhone()   { return phone   != null ? phone   : "—"; }
    public String getAddress() { return address != null ? address : "—"; }

    // Setters
    public void setId(int id)           { this.id = id; }
    public void setName(String name)    { this.name = name; }
    public void setContact(String c)    { this.contact = c; }
    public void setEmail(String email)  { this.email = email; }
    public void setPhone(String phone)  { this.phone = phone; }
    public void setAddress(String addr) { this.address = addr; }
}
