import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Vector;

public class AdminPanel {
    private JFrame frame;
    private JTable lostItemsTable;
    private JTable foundItemsTable;
    private DefaultTableModel lostItemsModel;
    private DefaultTableModel foundItemsModel;
    private Connection conn;

    // Color scheme
    private final Color PRIMARY_COLOR   = new Color(52, 152, 219);
    private final Color SECONDARY_COLOR = new Color(241, 241, 241);
    private final Color ACCENT_COLOR    = new Color(46, 204, 113);
    private final Color WARNING_COLOR   = new Color(231, 76, 60);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminPanel().frame.setVisible(true));
    }

    public AdminPanel() {
        initialize();
        connectToDatabase();
        loadData();
        frame.setVisible(true);
    }

    private void initialize() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        frame = new JFrame("Lost & Found Admin Panel");
        // Full screen
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().setBackground(SECONDARY_COLOR);
        frame.setLayout(new BorderLayout());

        // Header panel with title and logout
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(PRIMARY_COLOR);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        
        JLabel titleLabel = new JLabel("Lost & Found System - Admin Dashboard");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        logoutBtn.setBackground(WARNING_COLOR);
        logoutBtn.setForeground(Color.BLUE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.addActionListener(e -> {
            frame.dispose();
            new LoginPage();  // assumes LoginPage is in classpath
        });
        headerPanel.add(logoutBtn, BorderLayout.EAST);

        frame.add(headerPanel, BorderLayout.NORTH);

        // Tabbed Pane
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tabbedPane.setBackground(SECONDARY_COLOR);

        // Lost Items Tab
        JPanel lostItemsPanel = new JPanel(new BorderLayout());
        lostItemsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        lostItemsPanel.add(createSearchPanel("Lost Items"), BorderLayout.NORTH);
        lostItemsTable = createTable(new String[]{"ID","Item Name","Category","Date Lost","Location Lost","Status"});
        lostItemsModel = (DefaultTableModel) lostItemsTable.getModel();
        lostItemsPanel.add(new JScrollPane(lostItemsTable), BorderLayout.CENTER);
        lostItemsPanel.add(createButtonPanel(lostItemsTable, "lost_items"), BorderLayout.SOUTH);
        tabbedPane.addTab("Lost Items", lostItemsPanel);

        // Found Items Tab
        JPanel foundItemsPanel = new JPanel(new BorderLayout());
        foundItemsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        foundItemsPanel.add(createSearchPanel("Found Items"), BorderLayout.NORTH);
        foundItemsTable = createTable(new String[]{"ID","Item Name","Category","Date Found","Location Found","Status"});
        foundItemsModel = (DefaultTableModel) foundItemsTable.getModel();
        foundItemsPanel.add(new JScrollPane(foundItemsTable), BorderLayout.CENTER);
        foundItemsPanel.add(createButtonPanel(foundItemsTable, "found_items"), BorderLayout.SOUTH);
        tabbedPane.addTab("Found Items", foundItemsPanel);

        frame.add(tabbedPane, BorderLayout.CENTER);

        // Status bar
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.setBorder(BorderFactory.createMatteBorder(1,0,0,0,Color.LIGHT_GRAY));
        statusPanel.setBackground(Color.WHITE);
        JLabel statusLabel = new JLabel("Ready");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusPanel.add(statusLabel);
        frame.add(statusPanel, BorderLayout.SOUTH);
    }

    private JTable createTable(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setRowHeight(25);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    private JPanel createSearchPanel(String type) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(5,5,5,5)));

        JTextField searchField = new JTextField(15);
        JComboBox<String> categoryBox = new JComboBox<>(new String[]{"All","Bag","Wallet","Clothing","ID","Keys","Accessories","Others"});
        JComboBox<String> statusBox = new JComboBox<>(type.equals("Lost Items")?
            new String[]{"All","Open","Recovered"}
            : new String[]{"All","Open","Returned"});
        JButton searchBtn = new JButton("Search"); styleButton(searchBtn, PRIMARY_COLOR);

        panel.add(new JLabel("Search by ID:")); panel.add(searchField);
        panel.add(new JLabel("Category:")); panel.add(categoryBox);
        panel.add(new JLabel("Status:"));   panel.add(statusBox);
        panel.add(searchBtn);

        searchBtn.addActionListener(e -> searchItems(
            searchField.getText(), categoryBox.getSelectedItem().toString(),
            statusBox.getSelectedItem().toString(), type));

        return panel;
    }

    private JPanel createButtonPanel(JTable table, String tableName) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        panel.setBackground(Color.BLUE);
        JButton updateBtn = new JButton("Update Status"); styleButton(updateBtn, ACCENT_COLOR);
        JButton deleteBtn = new JButton("Delete"); styleButton(deleteBtn, WARNING_COLOR);
        updateBtn.addActionListener(e -> updateSelectedItem(table, tableName));
        deleteBtn.addActionListener(e -> deleteSelectedItem(table, tableName));
        panel.add(updateBtn); panel.add(deleteBtn);
        return panel;
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(bg); btn.setForeground(Color.BLUE); btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(5,15,5,15));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(bg.darker()); }
            @Override public void mouseExited(MouseEvent e)  { btn.setBackground(bg); }
        });
    }

    private void searchItems(String itemId, String category, String status, String type) {
        String query = "SELECT * FROM " + (type.equals("Lost Items") ? "lost_items" : "found_items") +
                " WHERE id LIKE ?";

        if (!"All".equals(category)) {
            query += " AND item_category LIKE ?";
        } else {
            query += " AND item_category LIKE '%'";
        }

        if (!"All".equals(status)) {
            query += " AND status LIKE ?";
        } else {
            query += " AND status LIKE '%'";
        }

        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, "%" + itemId + "%");

            int index = 2;
            if (!"All".equals(category)) stmt.setString(index++, "%" + category + "%");
            if (!"All".equals(status)) stmt.setString(index, "%" + status + "%");

            ResultSet rs = stmt.executeQuery();
            DefaultTableModel model = type.equals("Lost Items") ? lostItemsModel : foundItemsModel;
            model.setRowCount(0);

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));
                row.add(rs.getString("item_name"));
                row.add(rs.getString("item_category"));
                row.add(rs.getDate("date_" + (type.equals("Lost Items") ? "lost" : "found")));
                row.add(rs.getString("location_" + (type.equals("Lost Items") ? "lost" : "found")));
                row.add(rs.getString("status"));
                model.addRow(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Error searching items: " + e.getMessage(), 
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateSelectedItem(JTable table, String tableName) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(frame, "Please select a row to update.", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = table.getValueAt(selectedRow, 0).toString();
        String currentStatus = table.getValueAt(selectedRow, 5).toString();

        String newStatus = (String) JOptionPane.showInputDialog(
            frame,
            "Enter new status:",
            "Update Item Status",
            JOptionPane.PLAIN_MESSAGE,
            null,
            null,
            currentStatus);

        if (newStatus != null && !newStatus.trim().isEmpty()) {
            try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE " + tableName + " SET status = ? WHERE id = ?")) {
                stmt.setString(1, newStatus);
                stmt.setInt(2, Integer.parseInt(id));
                stmt.executeUpdate();
                loadData();
                JOptionPane.showMessageDialog(frame, "Status updated successfully.", 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(frame, "Error updating status: " + e.getMessage(), 
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedItem(JTable table, String tableName) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(frame, "Please select a row to delete.", 
                "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = table.getValueAt(selectedRow, 0).toString();
        String itemName = table.getValueAt(selectedRow, 1).toString();

        int confirm = JOptionPane.showConfirmDialog(
            frame, 
            "Are you sure you want to delete '" + itemName + "' (ID: " + id + ")?", 
            "Confirm Deletion", 
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
            
        if (confirm == JOptionPane.YES_OPTION) {
            try (PreparedStatement stmt = conn.prepareStatement(
                "DELETE FROM " + tableName + " WHERE id = ?")) {
                stmt.setInt(1, Integer.parseInt(id));
                stmt.executeUpdate();
                loadData();
                JOptionPane.showMessageDialog(frame, "Item deleted successfully.", 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(frame, "Error deleting item: " + e.getMessage(), 
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void connectToDatabase() {
        try {
            String url = "jdbc:mysql://localhost:3306/lostfound";
            String user = "root";
            String password = "root123";
            conn = DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, 
                "Failed to connect to database: " + e.getMessage(), 
                "Connection Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadData() {
        lostItemsModel.setRowCount(0);
        foundItemsModel.setRowCount(0);
        loadItems("Lost Items");
        loadItems("Found Items");
    }

    private void loadItems(String type) {
        String query = "SELECT * FROM " + (type.equals("Lost Items") ? "lost_items" : "found_items");
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            ResultSet rs = stmt.executeQuery();
            DefaultTableModel model = type.equals("Lost Items") ? lostItemsModel : foundItemsModel;

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));
                row.add(rs.getString("item_name"));
                row.add(rs.getString("item_category"));
                row.add(rs.getDate("date_" + (type.equals("Lost Items") ? "lost" : "found")));
                row.add(rs.getString("location_" + (type.equals("Lost Items") ? "lost" : "found")));
                row.add(rs.getString("status"));
                model.addRow(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, 
                "Error loading " + type + ": " + e.getMessage(), 
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}