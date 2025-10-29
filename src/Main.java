import java.sql.SQLException;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Config cfg = new Config();
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n=== Parking System ===");
            System.out.println("1. Admin Login");
            System.out.println("2. Customer Login");
            System.out.println("3. Customer Register");
            System.out.println("4. Exit");
            System.out.print("Choose option: ");
            String choice = sc.nextLine();

            switch (choice) {
                case "1":
                    System.out.print("Username: ");
                    String adminUser = sc.nextLine();
                    System.out.print("Password: ");
                    String adminPass = sc.nextLine();
                    if (cfg.adminLogin(adminUser, adminPass)) {
                        adminMenu(cfg);
                    } else {
                        System.out.println("Invalid admin credentials!");
                    }
                    break;

                case "2":
                    System.out.print("Username: ");
                    String cUser = sc.nextLine();
                    System.out.print("Password: ");
                    String cPass = sc.nextLine();
                    cfg.customerLogin(cUser, cPass);
                    break;

                case "3":
                    System.out.print("Username: ");
                    String regUser = sc.nextLine();
                    System.out.print("Password: ");
                    String regPass = sc.nextLine();
                    System.out.print("Email: ");
                    String regEmail = sc.nextLine();
                    cfg.registerCustomer(regUser, regPass, regEmail);
                    break;

                case "4":
                    System.out.println("Goodbye!");
                    System.exit(0);

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private static void adminMenu(Config cfg) {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("\n=== Admin Menu ===");
            System.out.println("1. Approve Pending Customers");
            System.out.println("2. View Customer Parking Records");
            System.out.println("3. View Parking Slots");
            System.out.println("4. Add Parking Slot");
            System.out.println("5. Delete Parking Slot");
            System.out.println("6. Logout");
            System.out.print("Choose option: ");
            String option = sc.nextLine();

            try {
                switch (option) {
                    case "1": cfg.approvePendingUsers(); break;
                    case "2": cfg.viewCustomerRecords(); break;
                    case "3": cfg.viewParkingSlots(); break;
                    case "4": cfg.addParkingSlot(); break;
                    case "5":
                        System.out.print("Enter slot number to delete: ");
                        int num = Integer.parseInt(sc.nextLine());
                        cfg.deleteParkingSlot(num);
                        break;
                    case "6": return;
                    default: System.out.println("Invalid choice."); break;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
