
import java.util.ArrayList;
import java.util.Scanner;
import java.sql.*;

public class Main {

    static ArrayList<Room> rooms = new ArrayList<>();
    static ArrayList<Booking> bookings = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);
    static int nextBookingId = 1001;

    static class Booking {
        int bookingId;
        String customerName, phone;
        Room room;
        int days;
        double totalAmount;
        boolean paid;

        Booking(int id, String name, String phone, Room room,
                int days, double total, boolean paid) {
            this.bookingId = id;
            this.customerName = name;
            this.phone = phone;
            this.room = room;
            this.days = days;
            this.totalAmount = total;
            this.paid = paid;
        }
    }

    public static void main(String[] args) {

        System.out.println("Hotel Reservation System Started!");

        initializeRooms();
        loadData();

        System.out.println("Rooms loaded: " + rooms.size());
        System.out.println("Bookings loaded: " + bookings.size());

        int choice;

        do {
            System.out.println("\n===== HOTEL RESERVATION SYSTEM =====");
            System.out.println("1. View Available Rooms");
            System.out.println("2. Book a Room");
            System.out.println("3. Cancel Reservation");
            System.out.println("4. View Booking Details");
            System.out.println("5. Payment");
            System.out.println("6. Exit");
            System.out.print("Enter your choice: ");

            choice = sc.nextInt();

            switch (choice) {
                case 1: viewRooms(); break;
                case 2: bookRoom(); break;
                case 3: cancelBooking(); break;
                case 4: viewBookings(); break;
                case 5: makePayment(); break;
                case 6: System.out.println("Thank you!"); break;
                default: System.out.println("Invalid choice!");
            }

        } while (choice != 6);

        sc.close();
    }

    static void initializeRooms() {

        String sql = "INSERT IGNORE INTO Rooms VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) return;

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                int[] numbers = {101, 102, 201, 202, 301};
                String[] categories = {
                    "Standard", "Standard", "Deluxe", "Deluxe", "Suite"
                };
                double[] prices = {1000, 1000, 2000, 2000, 3500};

                for (int i = 0; i < numbers.length; i++) {
                    ps.setInt(1, numbers[i]);
                    ps.setString(2, categories[i]);
                    ps.setDouble(3, prices[i]);
                    ps.setBoolean(4, true);
                    ps.executeUpdate();
                }
            }

        } catch (Exception e) {
            System.out.println("Room initialization error: " + e.getMessage());
        }
    }

    static void loadData() {

        rooms.clear();
        bookings.clear();

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {
                System.out.println("Database connection is null!");
                return;
            }

            System.out.println("Loading rooms from database...");

            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM Rooms")) {

                while (rs.next()) {
                    Room r = new Room(
                        rs.getInt("room_number"),
                        rs.getString("category"),
                        rs.getDouble("price")
                    );

                    r.available = rs.getBoolean("available");
                    rooms.add(r);
                }
            }

            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM Bookings")) {

                while (rs.next()) {

                    Room r = findRoom(rs.getInt("room_number"));

                    if (r != null) {
                        Booking b = new Booking(
                            rs.getInt("booking_id"),
                            rs.getString("customer_name"),
                            rs.getString("phone"),
                            r,
                            rs.getInt("days"),
                            rs.getDouble("total_amount"),
                            rs.getBoolean("paid")
                        );

                        bookings.add(b);
                    }

                    nextBookingId = Math.max(
                        nextBookingId,
                        rs.getInt("booking_id") + 1
                    );
                }
            }

            System.out.println("Database data loaded successfully!");

        } catch (Exception e) {
            System.out.println("Loading error: " + e.getMessage());
        }
    }

    static Room findRoom(int number) {
        for (Room r : rooms) {
            if (r.roomNumber == number) return r;
        }
        return null;
    }

    static void viewRooms() {

        System.out.println("\nAVAILABLE ROOMS");

        boolean found = false;

        for (Room r : rooms) {
            if (r.available) {
                found = true;
                System.out.println(
                    "Room: " + r.roomNumber +
                    " | Category: " + r.category +
                    " | Price: Rs." + r.price
                );
            }
        }

        if (!found) {
            System.out.println("No available rooms!");
        }
    }

    static void bookRoom() {

        viewRooms();

        System.out.print("Enter room number: ");
        int number = sc.nextInt();

        Room r = findRoom(number);

        if (r == null || !r.available) {
            System.out.println("Room not available!");
            return;
        }

        sc.nextLine();

        System.out.print("Customer name: ");
        String name = sc.nextLine();

        System.out.print("Phone number: ");
        String phone = sc.nextLine();

        System.out.print("Number of days: ");
        int days = sc.nextInt();

        if (days <= 0) {
            System.out.println("Invalid days!");
            return;
        }

        Booking b = new Booking(
            nextBookingId, name, phone, r, days,
            r.price * days, false
        );

        String insert = "INSERT INTO Bookings VALUES (?, ?, ?, ?, ?, ?, ?)";
        String update = "UPDATE Rooms SET available = false WHERE room_number = ? AND available = true";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) return;

            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(insert);
                 PreparedStatement ups = con.prepareStatement(update)) {

                ps.setInt(1, b.bookingId);
                ps.setString(2, b.customerName);
                ps.setString(3, b.phone);
                ps.setInt(4, r.roomNumber);
                ps.setInt(5, b.days);
                ps.setDouble(6, b.totalAmount);
                ps.setBoolean(7, false);
                ps.executeUpdate();

                ups.setInt(1, r.roomNumber);

                if (ups.executeUpdate() == 0) {
                    con.rollback();
                    System.out.println("Room is no longer available!");
                    return;
                }

                con.commit();

                bookings.add(b);
                r.available = false;
                nextBookingId++;

                System.out.println("Room booked successfully!");
                System.out.println("Booking ID: " + b.bookingId);
                System.out.println("Total Amount: Rs." + b.totalAmount);

            } catch (Exception e) {
                con.rollback();
                System.out.println("Booking error: " + e.getMessage());
            }

        } catch (Exception e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    static void cancelBooking() {

        System.out.print("Enter Booking ID: ");
        int id = sc.nextInt();

        Booking selected = null;

        for (Booking b : bookings) {
            if (b.bookingId == id) {
                selected = b;
                break;
            }
        }

        if (selected == null) {
            System.out.println("Booking not found!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) return;

            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM Bookings WHERE booking_id = ?");
                 PreparedStatement ups = con.prepareStatement(
                    "UPDATE Rooms SET available = true WHERE room_number = ?")) {

                ps.setInt(1, id);
                ps.executeUpdate();

                ups.setInt(1, selected.room.roomNumber);
                ups.executeUpdate();

                con.commit();

                selected.room.available = true;
                bookings.remove(selected);

                System.out.println("Booking cancelled successfully!");

            } catch (Exception e) {
                con.rollback();
                System.out.println("Cancellation error: " + e.getMessage());
            }

        } catch (Exception e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    static void viewBookings() {

        if (bookings.isEmpty()) {
            System.out.println("No bookings available!");
            return;
        }

        for (Booking b : bookings) {
            System.out.println("\nBooking ID: " + b.bookingId);
            System.out.println("Customer: " + b.customerName);
            System.out.println("Phone: " + b.phone);
            System.out.println("Room: " + b.room.roomNumber);
            System.out.println("Days: " + b.days);
            System.out.println("Total: Rs." + b.totalAmount);
            System.out.println("Payment: " + (b.paid ? "Paid" : "Pending"));
        }
    }

    static void makePayment() {

        System.out.print("Enter Booking ID: ");
        int id = sc.nextInt();

        Booking selected = null;

        for (Booking b : bookings) {
            if (b.bookingId == id) {
                selected = b;
                break;
            }
        }

        if (selected == null) {
            System.out.println("Booking not found!");
            return;
        }

        if (selected.paid) {
            System.out.println("Payment already completed!");
            return;
        }

        System.out.println("Amount: Rs." + selected.totalAmount);
        System.out.print("Confirm payment (1-Yes / 2-No): ");

        int confirm = sc.nextInt();

        if (confirm != 1) {
            System.out.println("Payment cancelled!");
            return;
        }

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                "UPDATE Bookings SET paid = TRUE WHERE booking_id = ?")) {

            if (con == null) return;

            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                selected.paid = true;
                System.out.println("Payment successful!");
            } else {
                System.out.println("Payment update failed!");
            }

        } catch (Exception e) {
            System.out.println("Payment error: " + e.getMessage());
        }
    }
}
