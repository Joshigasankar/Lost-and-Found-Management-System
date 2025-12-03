import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class LostFoundApp extends JFrame {
    // Color palette
    private static final Color PRIMARY = new Color(70, 130, 180);
    private static final Color SECONDARY = new Color(245, 245, 245);
    private static final Color ACCENT = new Color(46, 139, 87);
    private static final Color TEXT = new Color(51, 51, 51);

    // DATABASE SETTINGS
    private static final String DB_URL = "jdbc:mysql://localhost:3306/lostfound?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root123";

    private CardLayout cardLayout;
    private JPanel cardPanel;

    public LostFoundApp() {

        initializeDatabaseDriver();
        setupUI();
    }

    private void initializeDatabaseDriver() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "MySQL JDBC Driver not found!", "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void setupUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        setTitle("Lost & Found Management");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createSidebar(), BorderLayout.WEST);

        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        cardPanel.setBackground(SECONDARY);
        cardPanel.add(new HomePanel(), "home");
        cardPanel.add(new LostItemPanel(), "lost");
        cardPanel.add(new FoundItemPanel(), "found");

        add(cardPanel, BorderLayout.CENTER);
        cardLayout.show(cardPanel, "home");
        setVisible(true);
    }

    private JPanel createSidebar() {
        JPanel panel = new JPanel();
        panel.setBackground(PRIMARY.darker());
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(20, 10, 20, 10));

        JLabel title = new JLabel("Lost & Found");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(30));

        panel.add(makeNavButton("Home", "home"));
        panel.add(Box.createVerticalStrut(15));
        panel.add(makeNavButton("Report Lost", "lost"));
        panel.add(Box.createVerticalStrut(15));
        panel.add(makeNavButton("Report Found", "found"));
        panel.add(Box.createVerticalStrut(15));
        panel.add(makeLogoutButton());
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JButton makeNavButton(String text, String card) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(160, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setBackground(SECONDARY);
        btn.setForeground(TEXT);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> cardLayout.show(cardPanel, card));
        return btn;
    }

    private JButton makeLogoutButton() {
        JButton btn = new JButton("Logout");
        btn.setMaximumSize(new Dimension(160, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setBackground(SECONDARY);
        btn.setForeground(TEXT);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            dispose();
            new LoginPage().setVisible(true);
        });
        return btn;
    }

    private Connection connectDB() throws SQLException {
        try {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Database connection failed: " + e.getMessage(),
                "Connection Error",
                JOptionPane.ERROR_MESSAGE);
            throw e;
        }
    }

    private void sendEmail(String toEmail, String subject, String body) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                try {
                    String escapedSubject = subject.replace("\"", "\\\"");
                    String escapedBody = body.replace("\"", "\\\"")
                                           .replace("\n", "\\n");

                    ProcessBuilder pb = new ProcessBuilder(
                        "python",
                        "email_sender.py",
                        toEmail,
                        escapedSubject,
                        escapedBody
                    );
                    pb.redirectErrorStream(true);
                    Process process = pb.start();
                    StringBuilder consoleLog = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(process.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            consoleLog.append(line).append("\n");
                        }
                    }
                    int exitCode = process.waitFor();
                    if (exitCode != 0 || consoleLog.toString().toLowerCase().contains("error")) {
                        throw new RuntimeException("Email script error:\n" + consoleLog);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(LostFoundApp.this,
                        "Email sent successfully to " + toEmail,
                        "Email Status",
                        JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    String err = ex.getCause() != null
                                 ? ex.getCause().getMessage()
                                 : ex.getMessage();
                    JOptionPane.showMessageDialog(LostFoundApp.this,
                        "Failed to send email:\n" + err,
                        "Email Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    class HomePanel extends JPanel {
        HomePanel() {
            setBackground(SECONDARY);
            setLayout(new BorderLayout(0, 20));
            setBorder(new EmptyBorder(30, 30, 30, 30));

            JLabel header = new JLabel("Welcome to Lost & Found Management", SwingConstants.CENTER);
            header.setFont(new Font("Segoe UI", Font.BOLD, 24));
            header.setForeground(PRIMARY);
            add(header, BorderLayout.NORTH);

            JTextArea policies = new JTextArea(
                "1. Report items accurately.\n" +
                "2. Respect privacy.\n" +
                "3. Lost items held 30 days.\n" +
                "4. Report found items promptly.\n" +
                "5. Contact admin@lostfound.com."
            );
            policies.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            policies.setEditable(false);
            policies.setBackground(SECONDARY);
            policies.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(PRIMARY),
                "General Guidelines",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 18),
                TEXT
            ));
            add(policies, BorderLayout.CENTER);
        }
    }

    abstract class BaseFormPanel extends JPanel {
        GridBagConstraints gbc;
        BaseFormPanel() {
            setBackground(SECONDARY);
            setLayout(new GridBagLayout());
            setBorder(new EmptyBorder(30, 30, 30, 30));
            gbc = new GridBagConstraints();
            gbc.insets = new Insets(8, 8, 8, 8);
            gbc.fill = GridBagConstraints.HORIZONTAL;
        }

        void addTitle(String text, int y) {
            gbc.gridx = 0; gbc.gridy = y; gbc.gridwidth = 2; gbc.weightx = 0;
            JLabel lbl = new JLabel(text);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
            lbl.setForeground(PRIMARY);
            add(lbl, gbc);
            gbc.gridwidth = 1;
        }

        void addLabelField(String label, JComponent field, int y) {
            gbc.gridy = y; gbc.gridx = 0; gbc.weightx = 0;
            JLabel lbl = new JLabel(label);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
            add(lbl, gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            add(field, gbc);
        }

        void addLabelArea(String label, JTextArea area, int y) {
            gbc.gridy = y; gbc.gridx = 0; gbc.weightx = 0;
            JLabel lbl = new JLabel(label);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
            add(lbl, gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            area.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            add(new JScrollPane(area), gbc);
        }

        void addButton(String text, Color bg, int y, ActionListener act) {
            gbc.gridy = y; gbc.gridx = 0; gbc.gridwidth = 2; gbc.weightx = 0;
            JButton btn = new JButton(text);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
            btn.setBackground(bg);
            btn.setForeground(Color.BLUE);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(act);
            add(btn, gbc);
            gbc.gridwidth = 1;
        }
    }

    class LostItemPanel extends BaseFormPanel {
        private final JTextField itemName, brand, color, dateLost, locationLost, reporterName, mobileNo, email;
        private final JComboBox<String> category;
        private final JTextArea description;
        private final java.util.List<JCheckBox> features = new ArrayList<>();

        LostItemPanel() {
            int y = 0;
            addTitle("Report Lost Item", y++);

            itemName = new JTextField(20);
            category = new JComboBox<>(new String[]{"bag", "wallet", "clothing", "id", "keys", "accessories", "others"});
            brand = new JTextField(20);
            color = new JTextField(20);
            description = new JTextArea(4, 20);
            dateLost = new JTextField(20);
            locationLost = new JTextField(20);
            reporterName = new JTextField(20);
            mobileNo = new JTextField(20);
            email = new JTextField(20);

            addLabelField("Item Name:", itemName, y++);
            addLabelField("Category:", category, y++);
            addLabelField("Brand:", brand, y++);
            addLabelField("Color:", color, y++);
            addFeatures(y++);
            addLabelArea("Description:", description, y++);
            addLabelField("Date Lost (YYYY-MM-DD):", dateLost, y++);
            addLabelField("Location Lost:", locationLost, y++);
            addLabelField("Reporter Name:", reporterName, y++);
            addLabelField("Mobile No (10 digits):", mobileNo, y++);
            addLabelField("Email:", email, y++);
            addButton("Submit Lost Report", ACCENT, y, e -> saveLost());
        }

        private void addFeatures(int y) {
            gbc.gridy = y; gbc.gridx = 0; gbc.weightx = 0;
            JLabel lbl = new JLabel("Features:");
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
            add(lbl, gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            p.setBackground(SECONDARY);
            for (String f : new String[]{"Sticker", "Logo", "Zip", "Tag", "Strap", "None"}) {
                JCheckBox cb = new JCheckBox(f);
                cb.setBackground(SECONDARY);
                features.add(cb);
                p.add(cb);
            }
            add(p, gbc);
        }

        private void saveLost() {
            if (!validateForm()) return;

            String feat = getSelectedFeatures();
            String sql = """
    INSERT INTO lost_items
    (item_name, item_category, brand, color, features,
     description, date_lost, location_lost,
     reporter_name, mobile_no, email, status)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

  // instead of ps.setInt(12, 0);

            try (Connection conn = connectDB();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                setStatementParameters(ps, feat);
                int rowsAffected = ps.executeUpdate();
                
                if (rowsAffected > 0) {
                    showSuccessMessage();
                    sendConfirmationEmail();
                    clearForm();
                } else {
                    JOptionPane.showMessageDialog(this, 
                        "Failed to save lost item report", 
                        "Error", 
                        JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                handleSaveError(ex);
            }
        }

        private boolean validateForm() {
            if (itemName.getText().trim().isEmpty() || 
                dateLost.getText().trim().isEmpty() || 
                reporterName.getText().trim().isEmpty() || 
                mobileNo.getText().trim().isEmpty() ||
                email.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "Please fill all required fields", 
                    "Validation Error", 
                    JOptionPane.WARNING_MESSAGE);
                return false;
            }
            
            // Validate mobile number (10 digits)
            if (!mobileNo.getText().matches("\\d{10}")) {
                JOptionPane.showMessageDialog(this,
                    "Mobile number must be 10 digits",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
                return false;
            }
            
            try {
                Date.valueOf(dateLost.getText());
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(this, 
                    "Invalid date format. Please use YYYY-MM-DD", 
                    "Date Error", 
                    JOptionPane.ERROR_MESSAGE);
                return false;
            }
            
            return true;
        }

        private String getSelectedFeatures() {
            StringBuilder feat = new StringBuilder();
            for (JCheckBox cb : features) {
                if (cb.isSelected()) {
                    feat.append(cb.getText()).append(",");
                }
            }
            return feat.length() > 0 ? feat.substring(0, feat.length()-1) : "";
        }

        private void setStatementParameters(PreparedStatement ps, String feat) throws SQLException {
            ps.setString(1, itemName.getText());
            ps.setString(2, (String) category.getSelectedItem());
            ps.setString(3, brand.getText());
            ps.setString(4, color.getText());
            ps.setString(5, feat);
            ps.setString(6, description.getText());
            ps.setDate(7, Date.valueOf(dateLost.getText()));
            ps.setString(8, locationLost.getText());
            ps.setString(9, reporterName.getText());
            ps.setString(10, mobileNo.getText());
            ps.setString(11, email.getText());
            ps.setString(12, "open");
        }

        private void showSuccessMessage() {
            JOptionPane.showMessageDialog(this, 
                "Lost item reported successfully!", 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
        }

        private void sendConfirmationEmail() {
            String emailBody = "Dear " + reporterName.getText() + ",\n\n" +
                    "Thank you for reporting your lost item '" + itemName.getText() + "'.\n\n" +
                    "Report Details:\n" +
                    "Category: " + category.getSelectedItem() + "\n" +
                    "Brand: " + brand.getText() + "\n" +
                    "Color: " + color.getText() + "\n" +
                    "Date Lost: " + dateLost.getText() + "\n" +
                    "Location: " + locationLost.getText() + "\n\n" +
                    "We will notify you if your item is found.\n\n" +
                    "Lost & Found Team";
            
            sendEmail(email.getText(), "Lost Item Reported", emailBody);
        }

        private void handleSaveError(Exception ex) {
            String errorMsg = ex instanceof SQLException ? 
                "Database error: " + ex.getMessage() : 
                "Error: " + ex.getMessage();
                
            JOptionPane.showMessageDialog(this, 
                errorMsg, 
                ex instanceof SQLException ? "Database Error" : "Error", 
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }

        private void clearForm() {
            itemName.setText("");
            category.setSelectedIndex(0);
            brand.setText("");
            color.setText("");
            features.forEach(cb -> cb.setSelected(false));
            description.setText("");
            dateLost.setText("");
            locationLost.setText("");
            reporterName.setText("");
            mobileNo.setText("");
            email.setText("");
        }
    }

    class FoundItemPanel extends BaseFormPanel {
        private final JTextField itemName, brand, color, dateFound, locationFound, finderName, mobileNo, email;
        private final JComboBox<String> category;
        private final JTextArea description;
        private final java.util.List<JCheckBox> features = new ArrayList<>();

        FoundItemPanel() {
            int y = 0;
            addTitle("Report Found Item", y++);
            
            itemName = new JTextField(20);
            category = new JComboBox<>(new String[]{"bag", "wallet", "clothing", "id", "keys", "accessories", "others"});
            brand = new JTextField(20);
            color = new JTextField(20);
            description = new JTextArea(4, 20);
            dateFound = new JTextField(20);
            locationFound = new JTextField(20);
            finderName = new JTextField(20);
            mobileNo = new JTextField(20);
            email = new JTextField(20);

            addLabelField("Item Name:", itemName, y++);
            addLabelField("Category:", category, y++);
            addLabelField("Brand:", brand, y++);
            addLabelField("Color:", color, y++);
            addFeatures(y++);
            addLabelArea("Description:", description, y++);
            addLabelField("Date Found (YYYY-MM-DD):", dateFound, y++);
            addLabelField("Location Found:", locationFound, y++);
            addLabelField("Finder Name:", finderName, y++);
            addLabelField("Mobile No (10 digits):", mobileNo, y++);
            addLabelField("Email:", email, y++);
            addButton("Submit Found Report", ACCENT, y, e -> saveFound());
        }

        private void addFeatures(int y) {
            gbc.gridy = y; gbc.gridx = 0; gbc.weightx = 0;
            JLabel lbl = new JLabel("Features:");
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
            add(lbl, gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            p.setBackground(SECONDARY);
            for (String f : new String[]{"Sticker", "Logo", "Zip", "Tag", "Strap", "None"}) {
                JCheckBox cb = new JCheckBox(f);
                cb.setBackground(SECONDARY);
                features.add(cb);
                p.add(cb);
            }
            add(p, gbc);
        }

        private void saveFound() {
            if (!validateForm()) return;

            String feat = getSelectedFeatures();
            String sql = """
                INSERT INTO found_items
                (item_name, item_category, brand, color, features,
                 description, date_found, location_found,
                 finder_name, mobile_no, email, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

            try (Connection conn = connectDB();
                 PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                setStatementParameters(ps, feat);
                int rowsAffected = ps.executeUpdate();
                
                // inside FoundItemPanel.saveFound(), after rowsAffected > 0:
                if (rowsAffected > 0) {
                    // 1) notify any matched lost-item reporters
                    int matchesFound = checkForMatches(conn);
                    
                    // 2) thank the finder
                    String finderEmail = email.getText();
                    String finderBody = "Dear " + finderName.getText() + ",\n\n"
                            + "Thank you for reporting your found item '" 
                            + itemName.getText() + "'.\n\n"
                            + "Finder Details:\n"
                            + "Item: " + itemName.getText() + "\n"
                            + "Category: " + category.getSelectedItem() + "\n\n"
                            + "We appreciate your help in reuniting items with their owners.\n\n"
                            + "Lost & Found Team";
                    sendEmail(finderEmail, "Thank you for reporting your found item", finderBody);
                    
                    // 3) show single success message
                    showSuccessMessage(matchesFound);
                    
                    // 4) clear the form
                    clearForm();
                }
 else {
                    JOptionPane.showMessageDialog(this, 
                        "Failed to save found item report", 
                        "Error", 
                        JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                handleSaveError(ex);
            }
        }

        private boolean validateForm() {
            if (itemName.getText().trim().isEmpty() || 
                dateFound.getText().trim().isEmpty() || 
                finderName.getText().trim().isEmpty() || 
                mobileNo.getText().trim().isEmpty() ||
                email.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "Please fill all required fields", 
                    "Validation Error", 
                    JOptionPane.WARNING_MESSAGE);
                return false;
            }
            
            // Validate mobile number (10 digits)
            if (!mobileNo.getText().matches("\\d{10}")) {
                JOptionPane.showMessageDialog(this,
                    "Mobile number must be 10 digits",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
                return false;
            }
            
            try {
                Date.valueOf(dateFound.getText());
            } catch (IllegalArgumentException e) {
                JOptionPane.showMessageDialog(this, 
                    "Invalid date format. Please use YYYY-MM-DD", 
                    "Date Error", 
                    JOptionPane.ERROR_MESSAGE);
                return false;
            }
            
            return true;
        }

        private String getSelectedFeatures() {
            StringBuilder feat = new StringBuilder();
            for (JCheckBox cb : features) {
                if (cb.isSelected()) {
                    feat.append(cb.getText()).append(",");
                }
            }
            return feat.length() > 0 ? feat.substring(0, feat.length()-1) : "";
        }

        private void setStatementParameters(PreparedStatement ps, String feat) throws SQLException {
            ps.setString(1, itemName.getText());
            ps.setString(2, (String) category.getSelectedItem());
            ps.setString(3, brand.getText());
            ps.setString(4, color.getText());
            ps.setString(5, feat);
            ps.setString(6, description.getText());
            ps.setDate(7, Date.valueOf(dateFound.getText()));
            ps.setString(8, locationFound.getText());
            ps.setString(9, finderName.getText());
            ps.setString(10, mobileNo.getText());
            ps.setString(11, email.getText());
            ps.setString(12, "open"); // status
        }

        private int checkForMatches(Connection conn) throws SQLException {
            String sql = """
                SELECT * FROM lost_items 
                WHERE status = 'open'
                AND item_category = ?
                AND (item_name LIKE ? OR ? = '')
                AND (brand LIKE ? OR ? = '')
                AND (color LIKE ? OR ? = '')
                AND (features LIKE ? OR ? = '')
                AND (location_lost LIKE ? OR ? = '')
                """;
        
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                // Set parameters with less strict matching
                ps.setString(1, (String) category.getSelectedItem());
                ps.setString(2, "%" + itemName.getText() + "%");
                ps.setString(3, itemName.getText());
                ps.setString(4, "%" + brand.getText() + "%");
                ps.setString(5, brand.getText());
                ps.setString(6, "%" + color.getText() + "%");
                ps.setString(7, color.getText());
                ps.setString(8, "%" + getSelectedFeatures() + "%");
                ps.setString(9, getSelectedFeatures());
                ps.setString(10, "%" + locationFound.getText() + "%");
                ps.setString(11, locationFound.getText());
                
                try (ResultSet rs = ps.executeQuery()) {
                    int matchesFound = 0;
                    while (rs.next()) {
                        matchesFound++;
                        sendMatchNotification(conn, rs);
                    }
                    return matchesFound;
                }
            }
        }


        private void sendMatchNotification(Connection conn, ResultSet rs) throws SQLException {
            String lostEmail = rs.getString("email");
            String lostName = rs.getString("reporter_name");
            String lostItem = rs.getString("item_name");

            String subject = "Potential Match for Your Lost Item: " + lostItem;
            String body = "Dear " + lostName + ",\n\n" +
                    "We may have found your lost item '" + lostItem + "'.\n\n" +
                    "Finder's Details:\n" +
                    "Name: " + finderName.getText() + "\n" +
                    "Contact: " + mobileNo.getText() + "\n" +
                    "Email: " + email.getText() + "\n\n" +
                    "Item Description: " + description.getText() + "\n\n" +
                    "Please contact the finder if this matches your lost item.\n\n" +
                    "Lost & Found Team";

            System.out.println("Preparing to send match notification to: " + lostEmail);
            sendEmail(lostEmail, subject, body);
            markAsResolved(conn, rs.getInt("id"));
        }

        private void markAsResolved(Connection conn, int itemId) throws SQLException {
            String updateSql = "UPDATE lost_items SET status = 'recovered' WHERE id = ?";
            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setInt(1, itemId);
                updatePs.executeUpdate();
            }
        }

        private void showSuccessMessage(int matchesFound) {
            String message = "Found item reported successfully!";
            if (matchesFound > 0) {
                message += "\n\n" + matchesFound + " potential match(es) found. Notifications sent.";
            }
            JOptionPane.showMessageDialog(this, 
                message, 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
        }

        private void handleSaveError(Exception ex) {
            String errorMsg = ex instanceof SQLException ? 
                "Database error: " + ex.getMessage() : 
                "Error: " + ex.getMessage();
                
            JOptionPane.showMessageDialog(this, 
                errorMsg, 
                ex instanceof SQLException ? "Database Error" : "Error", 
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }

        private void clearForm() {
            itemName.setText("");
            category.setSelectedIndex(0);
            brand.setText("");
            color.setText("");
            features.forEach(cb -> cb.setSelected(false));
            description.setText("");
            dateFound.setText("");
            locationFound.setText("");
            finderName.setText("");
            mobileNo.setText("");
            email.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            LostFoundApp app = new LostFoundApp();
            app.setVisible(true);
        });
    }
} 