import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;

public class TravelAssistant extends JFrame {

    // Database credentials
    static final String URL = "jdbc:mysql://localhost:3306/travel_assistant";
    static final String USER = "root";
    static final String PASS = "aljith";

    Connection conn;

    JTextField idField, modelField, fuelField, tankField;
    JTable vehicleTable;
    JComboBox<String> vehicleBox;
    JTextField distanceField, speedField;
    JTable tripTable;

    public TravelAssistant() {
        // --- Basic Look & Feel ---
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("TabbedPane.selected", new Color(230, 245, 255));
            UIManager.put("Table.font", new Font("Segoe UI", Font.PLAIN, 20));
        } catch (Exception ignored) {}

        setTitle("🚗 Vehicle Travel Assistant");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(245, 247, 250));

        try {
            conn = DriverManager.getConnection(URL, USER, PASS);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database connection failed:\n" + e.getMessage());
            System.exit(1);
        }

        JLabel header = new JLabel("Vehicle Travel Assistant", SwingConstants.CENTER);
        header.setFont(new Font("Segoe UI", Font.BOLD, 24));
        header.setBorder(new EmptyBorder(10, 0, 10, 0));
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Manage Vehicles", createVehiclePanel());
        tabs.addTab("Plan Trip", createTripPanel());
        tabs.addTab("Trip History", createTripListPanel());

        add(tabs, BorderLayout.CENTER);

        setVisible(true);
    }

    private JPanel createVehiclePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(250, 252, 255));

        JPanel form = new JPanel(new GridLayout(5, 2, 10, 10));
        form.setBorder(new TitledBorder(new LineBorder(new Color(200, 220, 255), 2, true),
                "Add New Vehicle", TitledBorder.LEFT, TitledBorder.TOP, 
                new Font("Segoe UI", Font.BOLD, 16), new Color(0, 102, 204)));
        form.setBackground(Color.WHITE);
        form.setPreferredSize(new Dimension(400, 220));

        idField = new JTextField();
        modelField = new JTextField();
        fuelField = new JTextField();
        tankField = new JTextField();

        JButton addBtn = new JButton("Add Vehicle");
        addBtn.setBackground(new Color(0, 102, 204));
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        addBtn.addActionListener(e -> addVehicle());

        form.add(new JLabel("Vehicle ID:"));
        form.add(idField);
        form.add(new JLabel("Make & Model:"));
        form.add(modelField);
        form.add(new JLabel("Fuel (L/100km):"));
        form.add(fuelField);
        form.add(new JLabel("Fuel Tank (L):"));
        form.add(tankField);
        form.add(new JLabel(""));
        form.add(addBtn);

        vehicleTable = new JTable();
        vehicleTable.setRowHeight(24);
        vehicleTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        vehicleTable.setGridColor(new Color(230, 230, 230));
        vehicleTable.setSelectionBackground(new Color(204, 229, 255));

        JScrollPane scroll = new JScrollPane(vehicleTable);
        scroll.setBorder(new TitledBorder("Vehicle List"));
        panel.add(form, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        refreshVehicles();

        return panel;
    }

    private void addVehicle() {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO vehicles (id, make_model, fuel_consumption, fuel_tank) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, idField.getText().trim());
            ps.setString(2, modelField.getText().trim());
            ps.setDouble(3, Double.parseDouble(fuelField.getText().trim()));
            ps.setDouble(4, Double.parseDouble(tankField.getText().trim()));
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "✅ Vehicle added successfully!");
            idField.setText("");
            modelField.setText("");
            fuelField.setText("");
            tankField.setText("");
            refreshVehicles();
            refreshVehicleDropdown();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void refreshVehicles() {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM vehicles")) {
            DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Make/Model", "Fuel", "Tank"}, 0);
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getString("id"),
                        rs.getString("make_model"),
                        rs.getDouble("fuel_consumption"),
                        rs.getDouble("fuel_tank")
                });
            }
            vehicleTable.setModel(model);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private JPanel createTripPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel form = new JPanel(new GridLayout(4, 2, 10, 10));
        form.setBorder(new TitledBorder(new LineBorder(new Color(200, 220, 255), 2, true),
                "Plan a Trip", TitledBorder.LEFT, TitledBorder.TOP, 
                new Font("Segoe UI", Font.BOLD, 16), new Color(0, 102, 204)));
        form.setBackground(Color.WHITE);

        vehicleBox = new JComboBox<>();
        refreshVehicleDropdown();

        distanceField = new JTextField();
        speedField = new JTextField();

        JButton planBtn = new JButton("Plan Trip");
        planBtn.setBackground(new Color(0, 153, 102));
        planBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        planBtn.addActionListener(e -> planTrip());

        form.add(new JLabel("Vehicle:"));
        form.add(vehicleBox);
        form.add(new JLabel("Distance (km):"));
        form.add(distanceField);
        form.add(new JLabel("Avg Speed (km/h):"));
        form.add(speedField);
        form.add(new JLabel(""));
        form.add(planBtn);

        panel.add(form, BorderLayout.NORTH);
        return panel;
    }

    private void planTrip() {
        try {
            String vehicleId = (String) vehicleBox.getSelectedItem();
            double distance = Double.parseDouble(distanceField.getText().trim());
            double speed = Double.parseDouble(speedField.getText().trim());

            String vsql = "SELECT * FROM vehicles WHERE id = ?";
            double fuelConsumption, fuelTank;
            String makeModel;
            try (PreparedStatement ps = conn.prepareStatement(vsql)) {
                ps.setString(1, vehicleId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    JOptionPane.showMessageDialog(this, "Vehicle not found!");
                    return;
                }
                makeModel = rs.getString("make_model");
                fuelConsumption = rs.getDouble("fuel_consumption");
                fuelTank = rs.getDouble("fuel_tank");
            }

            double hours = distance / speed;
            double fuelUsed = (fuelConsumption / 100.0) * distance;
            boolean refuelNeeded = fuelUsed > fuelTank;

            String tripId = "T" + System.currentTimeMillis();
            String startTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            String sql = "INSERT INTO trips (id, vehicle_id, distance_km, avg_speed, start_time) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, tripId);
                ps.setString(2, vehicleId);
                ps.setDouble(3, distance);
                ps.setDouble(4, speed);
                ps.setString(5, startTime);
                ps.executeUpdate();
            }

            String msg = String.format("""
                    Trip planned for %s (%s)
                    Distance: %.1f km
                    ETA: %.2f hours
                    Fuel used: %.2f L (Tank: %.1f L)
                    %s
                    """, makeModel, vehicleId, distance, hours, fuelUsed, fuelTank,
                    refuelNeeded ? "⚠️ Refuel required!" : "✅ Sufficient fuel.");

            JOptionPane.showMessageDialog(this, msg);
            refreshTrips();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private JPanel createTripListPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(250, 252, 255));

        tripTable = new JTable();
        tripTable.setRowHeight(24);
        tripTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        JScrollPane scroll = new JScrollPane(tripTable);
        scroll.setBorder(new TitledBorder("Trip History"));
        panel.add(scroll, BorderLayout.CENTER);

        refreshTrips();
        return panel;
    }

    private void refreshTrips() {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("""
                SELECT t.id, v.make_model, t.distance_km, t.avg_speed, t.start_time
                FROM trips t
                JOIN vehicles v ON t.vehicle_id = v.id
                ORDER BY t.start_time DESC
            """)) {
            DefaultTableModel model = new DefaultTableModel(
                    new String[]{"Trip ID", "Vehicle", "Distance (km)", "Speed", "Start Time"}, 0);
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getString("id"),
                        rs.getString("make_model"),
                        rs.getDouble("distance_km"),
                        rs.getDouble("avg_speed"),
                        rs.getString("start_time")
                });
            }
            tripTable.setModel(model);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void refreshVehicleDropdown() {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM vehicles")) {
            vehicleBox.removeAllItems();
            while (rs.next()) {
                vehicleBox.addItem(rs.getString("id"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TravelAssistant::new);
    }
}