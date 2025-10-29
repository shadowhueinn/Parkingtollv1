public class Customer {
    private int id;
    private String username;
    private String email;
    private String password;
    private String status;

    public Customer(int id, String username, String email, String password, String status) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.status = status;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
