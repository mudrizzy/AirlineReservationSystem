import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.UUID;

public class AirlineReservationSystem extends JFrame {
    private static final String DB_URL =
        "jdbc:mysql://localhost:3306/skyroute_airline?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "YOUR_MYSQL_PASSWORD";

    private Connection connection;
    private int currentUserId = -1;
    private String currentUsername = "";
    private String currentRole = "";

    private JTextField loginUsername = new JTextField(15);
    private JPasswordField loginPassword = new JPasswordField(15);
    private DefaultTableModel flightModel;
    private JTable flightTable;
    private DefaultTableModel bookingModel;
    private JTable bookingTable;

    public AirlineReservationSystem() {
        super("SkyRoute Airline Reservation System");
        connectToDatabase();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        showLoginScreen();
    }

    private void connectToDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Could not connect to MySQL. Check that MySQL is running, " +
                "the database was created, and your username and password are correct.\n\n" +
                e.getMessage(),
                "Database Connection Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean databaseReady() {
        if (connection == null) {
            JOptionPane.showMessageDialog(this,
                "The database is not connected. Check your MySQL settings.",
                "Database Unavailable", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return true;
    }

    private void showLoginScreen() {
        getContentPane().removeAll();

        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(new Color(238, 244, 250));

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 195, 210)),
            BorderFactory.createEmptyBorder(25, 35, 25, 35)));
        panel.setBackground(Color.WHITE);

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 7, 7, 7);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;

        JLabel title = new JLabel("SkyRoute Airline Reservation System", JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 21));
        panel.add(title, c);

        c.gridwidth = 1;
        c.gridy++;
        panel.add(new JLabel("Username:"), c);
        c.gridx = 1;
        panel.add(loginUsername, c);

        c.gridx = 0;
        c.gridy++;
        panel.add(new JLabel("Password:"), c);
        c.gridx = 1;
        panel.add(loginPassword, c);

        JButton loginButton = new JButton("Log In");
        JButton registerButton = new JButton("Create Account");

        c.gridx = 0;
        c.gridy++;
        panel.add(loginButton, c);
        c.gridx = 1;
        panel.add(registerButton, c);

        loginButton.addActionListener(e -> login());
        registerButton.addActionListener(e -> register());

        outer.add(panel);
        add(outer);
        revalidate();
        repaint();
    }

    private void login() {
        if (!databaseReady()) return;

        String username = loginUsername.getText().trim();
        String password = new String(loginPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            message("Enter both username and password.");
            return;
        }

        String sql = "SELECT user_id, username, password, role FROM users WHERE username = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && password.equals(rs.getString("password"))) {
                    currentUserId = rs.getInt("user_id");
                    currentUsername = rs.getString("username");
                    currentRole = rs.getString("role");
                    showMainScreen();
                } else {
                    message("Incorrect username or password.");
                }
            }
        } catch (SQLException ex) {
            error("Login failed", ex);
        }
    }

    private void register() {
        if (!databaseReady()) return;

        JTextField name = new JTextField(18);
        JTextField email = new JTextField(18);
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Full name:"));
        panel.add(name);
        panel.add(new JLabel("Email:"));
        panel.add(email);
        panel.add(new JLabel("Username:"));
        panel.add(username);
        panel.add(new JLabel("Password:"));
        panel.add(password);

        int result = JOptionPane.showConfirmDialog(this, panel,
            "Create Customer Account", JOptionPane.OK_CANCEL_OPTION);

        if (result != JOptionPane.OK_OPTION) return;

        if (name.getText().trim().isEmpty()
            || email.getText().trim().isEmpty()
            || username.getText().trim().isEmpty()
            || new String(password.getPassword()).isEmpty()) {
            message("All fields are required.");
            return;
        }

        String sql = "INSERT INTO users(full_name,email,username,password,role) " +
                     "VALUES(?,?,?,?, 'CUSTOMER')";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name.getText().trim());
            ps.setString(2, email.getText().trim());
            ps.setString(3, username.getText().trim());
            ps.setString(4, new String(password.getPassword()));
            ps.executeUpdate();
            message("Account created. You can now log in.");
        } catch (SQLException ex) {
            error("Could not create account. Username or email may already exist.", ex);
        }
    }

    private void showMainScreen() {
        getContentPane().removeAll();

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        top.setBackground(new Color(25, 65, 105));

        JLabel welcome = new JLabel("SkyRoute  |  Welcome, " +
            currentUsername + " (" + currentRole + ")");
        welcome.setForeground(Color.WHITE);
        welcome.setFont(new Font("Arial", Font.BOLD, 15));

        JButton logout = new JButton("Log Out");
        top.add(welcome, BorderLayout.WEST);
        top.add(logout, BorderLayout.EAST);

        logout.addActionListener(e -> {
            currentUserId = -1;
            currentUsername = "";
            currentRole = "";
            showLoginScreen();
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Search Flights", buildFlightPanel());
        tabs.addTab("My Reservations", buildBookingsPanel());

        if ("ADMIN".equals(currentRole)) {
            tabs.addTab("Admin: Add Flight", buildAdminPanel());
        }

        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JPanel buildFlightPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JTextField origin = new JTextField(10);
        JTextField destination = new JTextField(10);
        JButton searchButton = new JButton("Search");
        JButton bookButton = new JButton("Book Selected Flight");

        search.add(new JLabel("From:"));
        search.add(origin);
        search.add(new JLabel("To:"));
        search.add(destination);
        search.add(searchButton);

        flightModel = new DefaultTableModel(
            new Object[]{"Flight ID", "Flight Number", "From", "To",
                "Departure", "Arrival", "Fare", "Available Seats"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        flightTable = new JTable(flightModel);
        flightTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        searchButton.addActionListener(e ->
            loadFlights(origin.getText().trim(), destination.getText().trim()));
        bookButton.addActionListener(e -> bookSelectedFlight());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(bookButton);

        panel.add(search, BorderLayout.NORTH);
        panel.add(new JScrollPane(flightTable), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        loadFlights("", "");
        return panel;
    }

    private void loadFlights(String origin, String destination) {
        if (!databaseReady()) return;

        flightModel.setRowCount(0);

        String sql = "SELECT f.flight_id, f.flight_number, f.origin, f.destination, " +
            "f.departure_time, f.arrival_time, f.fare, " +
            "(f.capacity - (SELECT COUNT(*) FROM bookings b " +
            "WHERE b.flight_id=f.flight_id AND b.status='CONFIRMED')) AS available " +
            "FROM flights f WHERE f.active=1 " +
            "AND (?='' OR LOWER(f.origin) LIKE LOWER(?)) " +
            "AND (?='' OR LOWER(f.destination) LIKE LOWER(?)) " +
            "ORDER BY f.departure_time";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, origin);
            ps.setString(2, "%" + origin + "%");
            ps.setString(3, destination);
            ps.setString(4, "%" + destination + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    flightModel.addRow(new Object[]{
                        rs.getInt("flight_id"),
                        rs.getString("flight_number"),
                        rs.getString("origin"),
                        rs.getString("destination"),
                        rs.getTimestamp("departure_time"),
                        rs.getTimestamp("arrival_time"),
                        rs.getBigDecimal("fare"),
                        rs.getInt("available")
                    });
                }
            }
        } catch (SQLException ex) {
            error("Could not load flights", ex);
        }
    }

    private void bookSelectedFlight() {
        if (!databaseReady()) return;

        int row = flightTable.getSelectedRow();

        if (row < 0) {
            message("Select a flight first.");
            return;
        }

        int flightId = Integer.parseInt(flightModel.getValueAt(row, 0).toString());
        String flightNumber = flightModel.getValueAt(row, 1).toString();
        int available = Integer.parseInt(flightModel.getValueAt(row, 7).toString());

        if (available <= 0) {
            message("This flight is full.");
            return;
        }

        JTextField passenger = new JTextField(18);
        JTextField seat = new JTextField(8);

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Passenger full name:"));
        panel.add(passenger);
        panel.add(new JLabel("Seat (example 12A):"));
        panel.add(seat);

        int result = JOptionPane.showConfirmDialog(this, panel,
            "Book Flight " + flightNumber, JOptionPane.OK_CANCEL_OPTION);

        if (result != JOptionPane.OK_OPTION) return;

        if (passenger.getText().trim().isEmpty() || seat.getText().trim().isEmpty()) {
            message("Passenger name and seat are required.");
            return;
        }

        String bookingReference = "SR" +
            UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();

        try {
            connection.setAutoCommit(false);

            String checkSql =
                "SELECT capacity, fare FROM flights WHERE flight_id=? FOR UPDATE";
            int capacity;
            java.math.BigDecimal fare;

            try (PreparedStatement ps = connection.prepareStatement(checkSql)) {
                ps.setInt(1, flightId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Flight no longer exists.");
                    capacity = rs.getInt("capacity");
                    fare = rs.getBigDecimal("fare");
                }
            }

            String countSql =
                "SELECT COUNT(*) FROM bookings WHERE flight_id=? AND status='CONFIRMED'";
            int booked;

            try (PreparedStatement ps = connection.prepareStatement(countSql)) {
                ps.setInt(1, flightId);

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    booked = rs.getInt(1);
                }
            }

            if (booked >= capacity) {
                connection.rollback();
                message("Sorry, this flight is now full.");
                return;
            }

            String insertSql =
                "INSERT INTO bookings(user_id,flight_id,passenger_name,seat_number," +
                "booking_reference,total_fare,status) VALUES(?,?,?,?,?,?,'CONFIRMED')";

            try (PreparedStatement ps = connection.prepareStatement(insertSql)) {
                ps.setInt(1, currentUserId);
                ps.setInt(2, flightId);
                ps.setString(3, passenger.getText().trim());
                ps.setString(4, seat.getText().trim().toUpperCase());
                ps.setString(5, bookingReference);
                ps.setBigDecimal(6, fare);
                ps.executeUpdate();
            }

            connection.commit();

            message("Reservation confirmed!\nBooking reference: " +
                bookingReference + "\nFlight: " + flightNumber +
                "\nTotal fare: $" + fare);

            loadBookings();
            loadFlights("", "");
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
            }
            error("Booking failed. The seat may already be reserved.", ex);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
        }
    }

    private JPanel buildBookingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        bookingModel = new DefaultTableModel(
            new Object[]{"Booking ID", "Reference", "Flight ID", "Passenger",
                "Seat", "Fare", "Status"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookingTable = new JTable(bookingModel);

        JButton refresh = new JButton("Refresh");
        JButton cancel = new JButton("Cancel Selected Reservation");

        refresh.addActionListener(e -> loadBookings());
        cancel.addActionListener(e -> cancelSelectedBooking());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(refresh);
        buttons.add(cancel);

        panel.add(new JScrollPane(bookingTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        loadBookings();
        return panel;
    }

    private void loadBookings() {
        if (!databaseReady() || bookingModel == null) return;

        bookingModel.setRowCount(0);

        String sql = "SELECT booking_id, booking_reference, flight_id, passenger_name, " +
            "seat_number, total_fare, status FROM bookings " +
            "WHERE user_id=? ORDER BY booking_id DESC";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookingModel.addRow(new Object[]{
                        rs.getInt("booking_id"),
                        rs.getString("booking_reference"),
                        rs.getInt("flight_id"),
                        rs.getString("passenger_name"),
                        rs.getString("seat_number"),
                        rs.getBigDecimal("total_fare"),
                        rs.getString("status")
                    });
                }
            }
        } catch (SQLException ex) {
            error("Could not load reservations", ex);
        }
    }

    private void cancelSelectedBooking() {
        int row = bookingTable.getSelectedRow();

        if (row < 0) {
            message("Select a reservation first.");
            return;
        }

        int bookingId = Integer.parseInt(bookingModel.getValueAt(row, 0).toString());
        String status = bookingModel.getValueAt(row, 6).toString();

        if (!"CONFIRMED".equals(status)) {
            message("Only confirmed reservations can be cancelled.");
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to cancel this reservation?",
            "Confirm Cancellation", JOptionPane.YES_NO_OPTION);

        if (answer != JOptionPane.YES_OPTION) return;

        String sql = "UPDATE bookings SET status='CANCELLED' " +
            "WHERE booking_id=? AND user_id=? AND status='CONFIRMED'";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, currentUserId);

            int changed = ps.executeUpdate();

            message(changed == 1 ? "Reservation cancelled." :
                "Reservation could not be cancelled.");

            loadBookings();
        } catch (SQLException ex) {
            error("Cancellation failed", ex);
        }
    }

    private JPanel buildAdminPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));

        JTextField number = new JTextField();
        JTextField origin = new JTextField();
        JTextField destination = new JTextField();
        JTextField departure = new JTextField("2026-12-15 09:00:00");
        JTextField arrival = new JTextField("2026-12-15 12:00:00");
        JTextField fare = new JTextField("150.00");
        JTextField capacity = new JTextField("100");

        panel.add(new JLabel("Flight number:"));
        panel.add(number);
        panel.add(new JLabel("Origin airport/city:"));
        panel.add(origin);
        panel.add(new JLabel("Destination airport/city:"));
        panel.add(destination);
        panel.add(new JLabel("Departure (YYYY-MM-DD HH:MM:SS):"));
        panel.add(departure);
        panel.add(new JLabel("Arrival (YYYY-MM-DD HH:MM:SS):"));
        panel.add(arrival);
        panel.add(new JLabel("Fare:"));
        panel.add(fare);
        panel.add(new JLabel("Seat capacity:"));
        panel.add(capacity);

        JButton add = new JButton("Add Flight");
        panel.add(new JLabel(""));
        panel.add(add);

        add.addActionListener(e -> {
            String sql = "INSERT INTO flights(flight_number,origin,destination," +
                "departure_time,arrival_time,fare,capacity,active) VALUES(?,?,?,?,?,?,?,1)";

            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, number.getText().trim());
                ps.setString(2, origin.getText().trim());
                ps.setString(3, destination.getText().trim());
                ps.setTimestamp(4, Timestamp.valueOf(departure.getText().trim()));
                ps.setTimestamp(5, Timestamp.valueOf(arrival.getText().trim()));
                ps.setBigDecimal(6, new java.math.BigDecimal(fare.getText().trim()));
                ps.setInt(7, Integer.parseInt(capacity.getText().trim()));
                ps.executeUpdate();
                message("Flight added successfully.");
            } catch (Exception ex) {
                error("Could not add flight. Check the date, fare, and capacity.", ex);
            }
        });

        return panel;
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    private void error(String title, Exception ex) {
        JOptionPane.showMessageDialog(this, title + ":\n" + ex.getMessage(),
            "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AirlineReservationSystem app = new AirlineReservationSystem();
            app.setVisible(true);
        });
    }
}
