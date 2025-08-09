package ExpenseTracker;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;

public class ExpenseTracker extends JFrame implements ActionListener {
    private DefaultTableModel model;
    private JTable table;
    private JTextField dateField, amountField, noteField;
    private JComboBox<String> categoryBox;
    private JButton addBtn, deleteBtn, saveBtn, loadBtn, clearBtn;
    private int nextId = 1;
    private final String dataFile = "expenses.csv";

    public ExpenseTracker() {
        setTitle("Expense Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 480);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // --- Input panel (top) ---
        JPanel inputPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        inputPanel.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
        dateField = new JTextField(10);
        gbc.gridx = 1; inputPanel.add(dateField, gbc);

        gbc.gridx = 2;
        inputPanel.add(new JLabel("Category:"), gbc);
        categoryBox = new JComboBox<>(new String[]{"Food", "Transport", "Shopping", "Bills", "Other"});
        gbc.gridx = 3; inputPanel.add(categoryBox, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        inputPanel.add(new JLabel("Amount:"), gbc);
        amountField = new JTextField(10);
        gbc.gridx = 1; inputPanel.add(amountField, gbc);

        gbc.gridx = 2;
        inputPanel.add(new JLabel("Note:"), gbc);
        noteField = new JTextField(20);
        gbc.gridx = 3; inputPanel.add(noteField, gbc);

        addBtn = new JButton("Add Expense");
        addBtn.addActionListener(this);
        gbc.gridx = 0; gbc.gridy = 2; inputPanel.add(addBtn, gbc);

        deleteBtn = new JButton("Delete Selected");
        deleteBtn.addActionListener(this);
        gbc.gridx = 1; inputPanel.add(deleteBtn, gbc);

        saveBtn = new JButton("Save CSV");
        saveBtn.addActionListener(this);
        gbc.gridx = 2; inputPanel.add(saveBtn, gbc);

        loadBtn = new JButton("Load CSV");
        loadBtn.addActionListener(this);
        gbc.gridx = 3; inputPanel.add(loadBtn, gbc);

        add(inputPanel, BorderLayout.NORTH);

        // --- Table center ---
        model = new DefaultTableModel(new Object[]{"ID", "Date", "Category", "Amount", "Note"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; } // read-only
        };
        table = new JTable(model);
        JScrollPane scroll = new JScrollPane(table);
        add(scroll, BorderLayout.CENTER);

        // --- Bottom ---
        JPanel bottom = new JPanel();
        clearBtn = new JButton("Clear All");
        clearBtn.addActionListener(this);
        bottom.add(clearBtn);
        add(bottom, BorderLayout.SOUTH);

        // Try loading existing data file automatically
        File f = new File(dataFile);
        if (f.exists()) {
            loadFromCSV();
        }
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == addBtn) addExpense();
        else if (e.getSource() == deleteBtn) deleteSelected();
        else if (e.getSource() == saveBtn) saveToCSV();
        else if (e.getSource() == loadBtn) loadFromCSV();
        else if (e.getSource() == clearBtn) clearAll();
    }

    private void addExpense() {
        String date = dateField.getText().trim();
        String category = (String) categoryBox.getSelectedItem();
        String amountStr = amountField.getText().trim();
        String note = noteField.getText().trim();

        if (date.isEmpty() || amountStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter date and amount.", "Input error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        double amount;
        try { amount = Double.parseDouble(amountStr); }
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Amount must be a number.", "Input error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // avoid commas in CSV by replacing with semicolons
        note = note.replace(",", ";");
        model.addRow(new Object[]{nextId++, date, category, String.format("%.2f", amount), note});
        dateField.setText("");
        amountField.setText("");
        noteField.setText("");
    }

    private void deleteSelected() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "No rows selected.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        for (int i = rows.length - 1; i >= 0; i--) {
            model.removeRow(rows[i]);
        }
    }

    private void clearAll() {
        int confirm = JOptionPane.showConfirmDialog(this, "Clear all expenses?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            model.setRowCount(0);
            nextId = 1;
        }
    }

    private void saveToCSV() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(dataFile))) {
            // header
            for (int c = 0; c < model.getColumnCount(); c++) {
                pw.print(model.getColumnName(c));
                if (c < model.getColumnCount() - 1) pw.print(",");
            }
            pw.println();
            // rows
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    String val = String.valueOf(model.getValueAt(r, c));
                    val = val.replace("\"", "'"); // simple sanitization
                    pw.print(val);
                    if (c < model.getColumnCount() - 1) pw.print(",");
                }
                pw.println();
            }
            JOptionPane.showMessageDialog(this, "Saved to " + dataFile);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFromCSV() {
        File f = new File(dataFile);
        if (!f.exists()) {
            JOptionPane.showMessageDialog(this, dataFile + " not found.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String header = br.readLine(); // skip header
            model.setRowCount(0);
            nextId = 1;
            String line;
            int maxId = 0;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length >= 5) {
                    // parse id and keep track so future IDs continue
                    int id = 0;
                    try { id = Integer.parseInt(parts[0]); } catch (Exception ex) { id = nextId; }
                    if (id > maxId) maxId = id;
                    model.addRow(new Object[]{parts[0], parts[1], parts[2], parts[3], parts[4]});
                }
            }
            nextId = Math.max(nextId, maxId + 1);
            JOptionPane.showMessageDialog(this, "Loaded " + model.getRowCount() + " rows from " + dataFile);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error loading: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ExpenseTracker app = new ExpenseTracker();
            app.setVisible(true);
        });
    }
}
