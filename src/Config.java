import java.sql.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Scanner;

public class Config {
    private Connection conn;

    public Config() {
        try {
            conn = DriverManager.getConnection("jdbc:sqlite:parking.db");
            createTables();
            initializeParkingSlots(); // default 50 slots
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== HASHING PASSWORD ====================
    public String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    // ==================== TABLE CREATION ====================
    private void createTables() throws SQLException {
        Statement st = conn.createStatement();
        st.execute("CREATE TABLE IF NOT EXISTS customers (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                   "username TEXT NOT NULL," +
                   "email TEXT NOT NULL UNIQUE," +
                   "password TEXT NOT NULL," +
                   "status TEXT NOT NULL)");
        st.execute("CREATE TABLE IF NOT EXISTS parking_slots (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                   "slot_number INTEGER NOT NULL UNIQUE," +
                   "is_occupied INTEGER NOT NULL DEFAULT 0)");
        st.execute("CREATE TABLE IF NOT EXISTS parking_records (" +
                   "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                   "customer_id INTEGER," +
                   "slot_id INTEGER," +
                   "entry_time TEXT," +
                   "exit_time TEXT," +
                   "fee INTEGER," +
                   "FOREIGN KEY(customer_id) REFERENCES customers(id)," +
                   "FOREIGN KEY(slot_id) REFERENCES parking_slots(id))");
    }

    // ==================== INITIALIZE 50 PARKING SLOTS ====================
    private void initializeParkingSlots() throws SQLException {
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery("SELECT COUNT(*) AS total FROM parking_slots");
        if (rs.next() && rs.getInt("total") == 0) {
            for (int i = 1; i <= 50; i++) {
                st.execute("INSERT INTO parking_slots(slot_number, is_occupied) VALUES(" + i + ", 0)");
            }
        }
    }

    // ==================== CUSTOMER REGISTRATION ====================
    public void registerCustomer(String username, String password, String email) {
        try {
            PreparedStatement check = conn.prepareStatement("SELECT * FROM customers WHERE email = ?");
            check.setString(1, email);
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                System.out.println("Email already exists. Registration failed.");
                return;
            }

            String hashed = hashPassword(password);
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO customers(username, email, password, status) VALUES(?,?,?,?)");
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, hashed);
            ps.setString(4, "pending");
            ps.executeUpdate();
            System.out.println("Registration successful! Wait for admin approval.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== ADMIN LOGIN ====================
    public boolean adminLogin(String username, String password) {
        return username.equals("admin") && password.equals("admin123");
    }

    // ==================== APPROVE PENDING CUSTOMERS ====================
    public void approvePendingUsers() {
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM customers WHERE status='pending'");
            Scanner sc = new Scanner(System.in);
            System.out.println("\n=== Pending Customers ===");
            while (rs.next()) {
                System.out.println("ID: " + rs.getInt("id") + " | Username: " + rs.getString("username") + " | Email: " + rs.getString("email"));
            }
            System.out.print("Enter Customer ID to approve: ");
            int id = Integer.parseInt(sc.nextLine());
            PreparedStatement ps = conn.prepareStatement("UPDATE customers SET status='approved' WHERE id=?");
            ps.setInt(1, id);
            ps.executeUpdate();
            System.out.println("Customer approved successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== CUSTOMER LOGIN ====================
    public void customerLogin(String username, String password) {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM customers WHERE username=?");
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                if (!rs.getString("status").equals("approved")) {
                    System.out.println("Your account is not approved yet.");
                    return;
                }
                String hashed = hashPassword(password);
                if (hashed.equals(rs.getString("password"))) {
                    System.out.println("Customer logged in!");
                    showParkingMenu(rs.getInt("id"), rs.getString("username"));
                } else {
                    System.out.println("Invalid credentials!");
                }
            } else {
                System.out.println("User not found!");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== CUSTOMER PARKING MENU ====================
    private void showParkingMenu(int customerId, String username) {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("\n=== Parking Menu ===");
            System.out.println("1. Park (50 PHP)");
            System.out.println("2. Exit Parking");
            System.out.println("3. Logout");
            System.out.print("Choose option: ");
            String choice = sc.nextLine();

            switch (choice) {
                case "1": parkVehicle(customerId); break;
                case "2": exitParking(customerId); break;
                case "3": return;
                default: System.out.println("Invalid choice."); break;
            }
        }
    }

    // ==================== PARK VEHICLE ====================
    private void parkVehicle(int customerId) {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM parking_slots WHERE is_occupied=0 LIMIT 1");
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int slotId = rs.getInt("id");
                PreparedStatement update = conn.prepareStatement("UPDATE parking_slots SET is_occupied=1 WHERE id=?");
                update.setInt(1, slotId);
                update.executeUpdate();

                PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO parking_records(customer_id, slot_id, entry_time, fee) VALUES(?,?,?,?)");
                insert.setInt(1, customerId);
                insert.setInt(2, slotId);
                insert.setString(3, LocalDateTime.now().toString());
                insert.setInt(4, 50);
                insert.executeUpdate();
                System.out.println("Parked successfully at slot #" + rs.getInt("slot_number"));
            } else {
                System.out.println("No available parking slots.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== EXIT PARKING ====================
    private void exitParking(int customerId) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT pr.id, ps.slot_number FROM parking_records pr " +
                "JOIN parking_slots ps ON pr.slot_id = ps.id " +
                "WHERE pr.customer_id=? AND pr.exit_time IS NULL");
            ps.setInt(1, customerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int recordId = rs.getInt("id");
                int slotNum = rs.getInt("slot_number");
                PreparedStatement updateRecord = conn.prepareStatement("UPDATE parking_records SET exit_time=? WHERE id=?");
                updateRecord.setString(1, LocalDateTime.now().toString());
                updateRecord.setInt(2, recordId);
                updateRecord.executeUpdate();

                PreparedStatement updateSlot = conn.prepareStatement(
                        "UPDATE parking_slots SET is_occupied=0 WHERE slot_number=?");
                updateSlot.setInt(1, slotNum);
                updateSlot.executeUpdate();

                System.out.println("Exited parking. Fee: 50 PHP");
            } else {
                System.out.println("You are not parked currently.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== VIEW PARKING SLOTS ====================
    public void viewParkingSlots() throws SQLException {
        ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM parking_slots");
        System.out.println("\n=== Parking Slots ===");
        while (rs.next()) {
            System.out.println("Slot #" + rs.getInt("slot_number") +
                               " | Occupied: " + (rs.getInt("is_occupied") == 1 ? "Yes" : "No"));
        }
    }

    // ==================== ADD PARKING SLOT ====================
    public void addParkingSlot() throws SQLException {
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter slot number to add: ");
        int num = Integer.parseInt(sc.nextLine());
        PreparedStatement ps = conn.prepareStatement("INSERT INTO parking_slots(slot_number, is_occupied) VALUES(?,0)");
        ps.setInt(1, num);
        ps.executeUpdate();
        System.out.println("Parking slot added successfully!");
    }

    // ==================== DELETE PARKING SLOT ====================
    public void deleteParkingSlot(int slotNumber) throws SQLException {
        PreparedStatement check = conn.prepareStatement("SELECT * FROM parking_records pr " +
                "JOIN parking_slots ps ON pr.slot_id=ps.id " +
                "WHERE ps.slot_number=? AND pr.exit_time IS NULL");
        check.setInt(1, slotNumber);
        ResultSet rs = check.executeQuery();
        if (rs.next()) {
            System.out.println("Cannot delete slot. It is currently occupied by a customer.");
            return;
        }

        PreparedStatement delete = conn.prepareStatement("DELETE FROM parking_slots WHERE slot_number=?");
        delete.setInt(1, slotNumber);
        delete.executeUpdate();
        System.out.println("Parking slot deleted successfully!");
    }

    // ==================== VIEW CUSTOMER PARKING RECORDS ====================
    public void viewCustomerRecords() throws SQLException {
        ResultSet rs = conn.createStatement().executeQuery(
                "SELECT pr.id, c.username, c.email, ps.slot_number, pr.entry_time, pr.exit_time, pr.fee " +
                "FROM parking_records pr " +
                "JOIN customers c ON pr.customer_id = c.id " +
                "JOIN parking_slots ps ON pr.slot_id = ps.id " +
                "ORDER BY pr.id ASC");
        System.out.println("\n=== Customer Parking Records ===");
        while (rs.next()) {
            System.out.println("Record ID: " + rs.getInt("id") +
                    " | Customer: " + rs.getString("username") +
                    " | Email: " + rs.getString("email") +
                    " | Slot #" + rs.getInt("slot_number") +
                    " | Entry: " + rs.getString("entry_time") +
                    " | Exit: " + (rs.getString("exit_time") == null ? "Still parked" : rs.getString("exit_time")) +
                    " | Fee: " + rs.getInt("fee") + " PHP");
        }
    }
}
