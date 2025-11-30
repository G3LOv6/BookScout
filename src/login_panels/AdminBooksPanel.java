package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdminBooksPanel extends JPanel {

    private final Color BG_LIGHT       = new Color(248, 250, 252);
    private final Color CARD_WHITE     = Color.WHITE;
    private final Color TEXT_DARK      = new Color(17, 24, 39);
    private final Color TEXT_MUTED     = new Color(107, 114, 128);
    private final Color PRIMARY_BLUE   = new Color(65, 105, 225);
    private final Color PRIMARY_BLUE_SOFT  = new Color(230, 238, 255);
    private final Color BORDER_LIGHT   = new Color(229, 231, 235);
    private final Color DANGER_RED     = new Color(239, 68, 68);
    private final Color WARNING_AMBER  = new Color(245, 158, 11);

    private JTable booksTable;
    private DefaultTableModel booksModel;
    
    // store_id lookup
    private JComboBox<String> storeCombo;
    private Map<String, Integer> storeNameToId = new LinkedHashMap<>();
    
    // Inputs
    private JTextField titleField;
    private JTextField authorField;
    private JComboBox<String> genreCombo;
    private JTextField priceField;
    private JTextField stockField;
    private JComboBox<String> conditionCombo;
    private JComboBox<String> colorHexCombo;
    private JTextField imagePathField; // ADDED: Image Path Field
    private JTextField filterField;

    // For editing
    private Integer selectedBookId = null;

    public AdminBooksPanel() {
        setLayout(new BorderLayout(15, 15));
        setOpaque(false);
        setBorder(new EmptyBorder(20, 25, 20, 25));
        setBackground(BG_LIGHT);

        add(createHeader(), BorderLayout.NORTH);
        add(createCenter(), BorderLayout.CENTER);
        add(createActions(), BorderLayout.SOUTH);

        loadStoresIntoCombo();
        loadBooks();
    }

    // ============================================================
    //  HEADER
    // ============================================================

    private JComponent createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Books");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        JLabel subtitle = new JLabel("Add and maintain books across all bookstores.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(subtitle);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        filterField = new JTextField("Search by title or author...");
        filterField.setPreferredSize(new Dimension(260, 34));
        styleSearchField(filterField);

        JButton clearFilterBtn = createPillButton("Clear", WARNING_AMBER, true);
        clearFilterBtn.addActionListener(e -> {
            filterField.setText("");
            applyFilter("");
        });

        filterField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if ("Search by title or author...".equals(filterField.getText())) {
                    filterField.setText("");
                    filterField.setForeground(TEXT_DARK);
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (filterField.getText().trim().isEmpty()) {
                    filterField.setText("Search by title or author...");
                    filterField.setForeground(TEXT_MUTED);
                    applyFilter("");
                }
            }
        });

        filterField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void changed() {
                String text = filterField.getText();
                if ("Search by title or author...".equals(text)) applyFilter("");
                else applyFilter(text);
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { changed(); }
        });

        right.add(filterField);
        right.add(clearFilterBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void styleSearchField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setForeground(TEXT_MUTED);
        field.setBackground(CARD_WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT),
                new EmptyBorder(6, 10, 6, 10)
        ));
    }

    private void applyFilter(String text) {
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(booksModel);
        booksTable.setRowSorter(sorter);
        if (text == null || text.isBlank()) {
            sorter.setRowFilter(null);
        } else {
            // title or author
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text.trim(), 2, 3));
        }
    }

    // ============================================================
    //  CENTER (TABLE + FORM)
    // ============================================================

    private JComponent createCenter() {
        JPanel center = new JPanel(new BorderLayout(15, 15));
        center.setOpaque(false);

        booksModel = new DefaultTableModel(
                new Object[]{"ID", "Store", "Title", "Author", "Genre", "Price", "Stock", "Condition"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        booksTable = new JTable(booksModel);
        booksTable.setRowHeight(28);
        booksTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        booksTable.getTableHeader().setReorderingAllowed(false);
        styleTable(booksTable);

        // Load selected row into form for editing
        booksTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int viewRow = booksTable.getSelectedRow();
            if (viewRow == -1) {
                selectedBookId = null;
                clearForm();
                return;
            }
            int modelRow = booksTable.convertRowIndexToModel(viewRow);

            selectedBookId = (Integer) booksModel.getValueAt(modelRow, 0); // ID
            String storeName = (String) booksModel.getValueAt(modelRow, 1);
            String title     = (String) booksModel.getValueAt(modelRow, 2);
            String author    = (String) booksModel.getValueAt(modelRow, 3);
            String genre     = (String) booksModel.getValueAt(modelRow, 4);
            Object priceObj  = booksModel.getValueAt(modelRow, 5);
            Object stockObj  = booksModel.getValueAt(modelRow, 6);
            String cond      = (String) booksModel.getValueAt(modelRow, 7);

            storeCombo.setSelectedItem(storeName);
            titleField.setText(title);
            authorField.setText(author);
            genreCombo.setSelectedItem(genre);
            priceField.setText(priceObj != null ? priceObj.toString() : "");
            stockField.setText(stockObj != null ? stockObj.toString() : "");
            conditionCombo.setSelectedItem(cond);
            
            // Fetch extra fields (Color Hex, Image Path) from DB
            loadExtraBookFields(selectedBookId);
        });

        JScrollPane tableScroll = new JScrollPane(booksTable);
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        // modern scrollbars for table
        if (tableScroll.getVerticalScrollBar() != null) {
            tableScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        }
        if (tableScroll.getHorizontalScrollBar() != null) {
            tableScroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        }

        JPanel tableCard = new ModernCard();
        tableCard.setLayout(new BorderLayout());
        JLabel tableTitle = new JLabel("Inventory Overview");
        tableTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        tableTitle.setForeground(TEXT_DARK);
        tableTitle.setBorder(new EmptyBorder(0, 0, 10, 0));
        tableCard.add(tableTitle, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);

        center.add(tableCard, BorderLayout.CENTER);
        center.add(createFormCard(), BorderLayout.EAST);
        return center;
    }

    private JPanel createFormCard() {
        JPanel formCard = new ModernCard();
        formCard.setLayout(new BorderLayout());
        formCard.setPreferredSize(new Dimension(330, 0));

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel formTitle = new JLabel("Book Details");
        formTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        formTitle.setForeground(TEXT_DARK);
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        // store
        storeCombo      = new JComboBox<>();
        styleModernCombo(storeCombo, "Select store...");

        titleField      = new JTextField();
        authorField     = new JTextField();
        // genre dropdown
        String[] genres = {
                "Fantasy", "Mystery/Thriller", "Sci-Fi", "Historical", "Horror",
                "Action/Adventure", "Educational", "Manga", "Romance", "Fiction",
                "Non-Fiction", "Biography/Autobiography"
        };
        genreCombo = new JComboBox<>(genres);
        styleModernCombo(genreCombo, "Select genre...");
        genreCombo.setSelectedIndex(-1);

        priceField      = new JTextField();
        stockField      = new JTextField("1");

        // condition
        conditionCombo  = new JComboBox<>(new String[]{"new", "used_good", "used_fair"});
        styleModernCombo(conditionCombo, "Select condition...");
        conditionCombo.setSelectedIndex(-1);

        // color hex dropdown
        String[] colors = {
                "#0D6EFD", "#0054D2", "#1D4ED8", "#2563EB", "#3B82F6", "#60A5FA", "#93C5FD", "#A7C7E7",
                "#1E293B", "#0F172A", "#334155", "#475569", "#64748B", "#94A3B8",
                "#14B8A6", "#0D9488", "#99F6E4",
                "#6366F1", "#4F46E5", "#C7D2FE",
                "#F43F5E", "#FB7185", "#FECDD3",
                "#F59E0B", "#FBBF24", "#FDE68A",
                "#10B981", "#34D399", "#6EE7B7",
                "#111827", "#1F2937", "#E5E7EB", "#F3F4F6", "#F9FAFB",
                "#FFFFFF", "#000000", "#333333"
        };
        colorHexCombo = new JComboBox<>(colors);
        styleModernColorCombo(colorHexCombo, "Select color...");
        colorHexCombo.setSelectedIndex(-1);

        // ADDED: Initialize Image Path Field
        imagePathField = new JTextField("/login_panels/example.jpg");

        inner.add(formTitle);
        inner.add(Box.createVerticalStrut(10));
        inner.add(labeledField("Store", storeCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Title", titleField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Author", authorField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Genre", genreCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Price", priceField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Stock", stockField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Condition", conditionCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Color Hex", colorHexCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Image Path", imagePathField)); // ADDED: Add to UI
        inner.add(Box.createVerticalGlue());

        formCard.add(inner, BorderLayout.CENTER);
        return formCard;
    }

    private JPanel labeledField(String label, JComponent field) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(TEXT_MUTED);
        if (field instanceof JTextField || field instanceof JComboBox) {
            field.setAlignmentX(Component.LEFT_ALIGNMENT);
            field.setPreferredSize(new Dimension(Short.MAX_VALUE, 30));
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            field.setMinimumSize(new Dimension(0, 30));
            field.setFont(new Font("SansSerif", Font.PLAIN, 13));
            if (field instanceof JTextField tf) {
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_LIGHT),
                        new EmptyBorder(6, 10, 6, 10)
                ));
            }
        }

        panel.add(l);
        panel.add(Box.createVerticalStrut(3));
        panel.add(field);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setForeground(TEXT_DARK);
        table.setBackground(CARD_WHITE);
        table.setFillsViewportHeight(true);
        table.setRowHeight(26);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(PRIMARY_BLUE_SOFT);
        table.setSelectionForeground(TEXT_DARK);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setForeground(TEXT_MUTED);
        header.setBackground(new Color(248, 250, 252));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT));
    }

    // ============================================================
    //  MODERN MINIMALIST COMBOBOXES
    // ============================================================

    private void styleModernCombo(JComboBox<?> combo, String placeholder) {
        combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        combo.setBackground(CARD_WHITE);
        combo.setForeground(TEXT_DARK);
        combo.setFocusable(false);
        combo.setOpaque(false);
        combo.setBorder(new RoundedBorder(BORDER_LIGHT, 10));

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(0, 0, 0, 0));
                        g2.fillRect(0, 0, getWidth(), getHeight());

                        int w = getWidth();
                        int h = getHeight();
                        int size = 7;
                        int x = (w - size) / 2;
                        int y = (h - size) / 2 + 1;

                        g2.setStroke(new BasicStroke(1.4f));
                        g2.setColor(new Color(148, 163, 184));
                        g2.drawLine(x, y, x + size / 2, y + size / 2);
                        g2.drawLine(x + size / 2, y + size / 2, x + size, y);
                        g2.dispose();
                    }
                };
                button.setBorder(BorderFactory.createEmptyBorder());
                button.setContentAreaFilled(false);
                button.setFocusPainted(false);
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_WHITE);
                g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
                g2.dispose();
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {

                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);

                lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
                lbl.setBorder(new EmptyBorder(3, 10, 3, 10));

                boolean isPlaceholder = (placeholder != null &&
                        index == -1 && combo.getSelectedIndex() == -1);

                if (isPlaceholder) {
                    lbl.setText(placeholder);
                    lbl.setForeground(TEXT_MUTED);
                } else {
                    lbl.setForeground(TEXT_DARK);
                }

                if (isSelected && index >= 0) {
                    lbl.setBackground(PRIMARY_BLUE_SOFT);
                    lbl.setForeground(TEXT_DARK);
                } else if (index >= 0) {
                    lbl.setBackground(Color.WHITE);
                }

                return lbl;
            }
        });

        // apply ModernScrollBarUI to popup
        combo.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                Object comp = combo.getUI().getAccessibleChild(combo, 0);
                if (comp instanceof JPopupMenu popup) {
                    JScrollPane scroll = findScrollPane(popup);
                    if (scroll != null) {
                        if (scroll.getVerticalScrollBar() != null) {
                            scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
                        }
                        if (scroll.getHorizontalScrollBar() != null) {
                            scroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
                        }
                    }
                }
            }
            @Override public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}
            @Override public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });
    }

    private void styleModernColorCombo(JComboBox<String> combo, String placeholder) {
        styleModernCombo(combo, placeholder);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {

                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);

                lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
                lbl.setBorder(new EmptyBorder(3, 10, 3, 10));

                boolean isPlaceholder = (placeholder != null &&
                        index == -1 && combo.getSelectedIndex() == -1);

                if (isPlaceholder) {
                    lbl.setText(placeholder);
                    lbl.setForeground(TEXT_MUTED);
                    lbl.setIcon(null);
                } else {
                    String hex = value != null ? value.toString() : "";
                    lbl.setText(hex);
                    lbl.setForeground(TEXT_DARK);
                    lbl.setIcon(new ColorIcon(hex, 16, 10, BORDER_LIGHT));
                }

                if (isSelected && index >= 0) {
                    lbl.setBackground(PRIMARY_BLUE_SOFT);
                    lbl.setForeground(TEXT_DARK);
                } else if (index >= 0) {
                    lbl.setBackground(Color.WHITE);
                }

                return lbl;
            }
        });
    }

    private JScrollPane findScrollPane(Container c) {
        for (Component child : c.getComponents()) {
            if (child instanceof JScrollPane sp) {
                return sp;
            } else if (child instanceof Container cc) {
                JScrollPane result = findScrollPane(cc);
                if (result != null) return result;
            }
        }
        return null;
    }

    // rounded border for combos
    private static class RoundedBorder implements javax.swing.border.Border {
        private final Color color;
        private final int arc;

        RoundedBorder(Color color, int arc) {
            this.color = color;
            this.arc = arc;
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(4, 8, 4, 8);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
            g2.dispose();
        }
    }

    // color chip icon
    private static class ColorIcon implements Icon {
        private final Color color;
        private final int width;
        private final int height;
        private final Color borderColor;
        ColorIcon(String hex, int width, int height, Color borderColor) {
            Color c;
            try {
                c = Color.decode(hex);
            } catch (Exception e) {
                c = Color.LIGHT_GRAY;
            }
            this.color = c;
            this.width = width;
            this.height = height;
            this.borderColor = borderColor;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(x, y, width, height, 6, 6);
            g2.setColor(borderColor);
            g2.drawRoundRect(x, y, width, height, 6, 6);
            g2.dispose();
        }

        @Override
        public int getIconWidth() { return width; }
        @Override
        public int getIconHeight() { return height; }
    }

    private static class ModernCard extends JPanel {
        ModernCard() {
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 18, 18));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(15, 23, 42, 15));
            g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 14, 14);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 14, 14);
            g2.dispose();
        }
    }

    // ============================================================
    //  BOTTOM ACTION BAR
    // ============================================================

    private JPanel createActions() {
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(8, 0, 0, 0));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        JButton addBtn    = createPillButton("Add Book", PRIMARY_BLUE, false);
        JButton updateBtn = createPillButton("Update Selected", PRIMARY_BLUE, true);
        JButton deleteBtn = createPillButton("Delete Selected", DANGER_RED, false);

        addBtn.addActionListener(e -> addBook());
        updateBtn.addActionListener(e -> updateBook());
        deleteBtn.addActionListener(e -> deleteBook());

        right.add(addBtn);
        right.add(updateBtn);
        right.add(deleteBtn);
        actions.add(right, BorderLayout.EAST);
        return actions;
    }

    private JButton createPillButton(String text, Color color, boolean outline) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = outline ? new Color(color.getRed(), color.getGreen(), color.getBlue(), 26) : color;
                Color fill;
                if (getModel().isPressed()) fill = base.darker();
                else if (getModel().isRollover()) fill = base.brighter();
                else fill = base;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                if (outline) {
                    g2.setColor(color);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                }
                g2.setColor(outline ? color.darker() : Color.WHITE);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(6, 16, 6, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ============================================================
    //  DB OPERATIONS
    // ============================================================

    private void loadStoresIntoCombo() {
        storeCombo.removeAllItems();
        storeNameToId.clear();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "SELECT id, name FROM bookstores ORDER BY name ASC";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                storeCombo.addItem(name);
                storeNameToId.put(name, id);
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error loading stores for combo: " + e.getMessage(),
                    "Error");
        }
    }

    public void loadBooks() {
        booksModel.setRowCount(0);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql =
                    "SELECT b.id, s.name AS store_name, b.title, b.author, b.genre, " +
                    "       b.price, b.stock, b.condition " +
                    "FROM books b " +
                    "JOIN bookstores s ON b.store_id = s.id " +
                    "ORDER BY b.id ASC";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                booksModel.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("store_name"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getString("genre"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock"),
                        rs.getString("condition")
                });
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error loading books: " + e.getMessage(),
                    "Error");
        }
    }

    private void addBook() {
        String storeName = (String) storeCombo.getSelectedItem();
        if (storeName == null) {
            ModernDialog.showWarning(this,
                    "Please add a bookstore first (in Stores tab) and select it.",
                    "No Store");
            return;
        }

        Integer storeId = storeNameToId.get(storeName);
        if (storeId == null) {
            ModernDialog.showError(this,
                    "Selected store not found in map.",
                    "Error");
            return;
        }

        String title      = titleField.getText().trim();
        String author     = authorField.getText().trim();
        String genre      = (String) genreCombo.getSelectedItem();
        String priceStr   = priceField.getText().trim();
        String stockStr   = stockField.getText().trim();
        String condition  = (String) conditionCombo.getSelectedItem();
        String colorHex   = (String) colorHexCombo.getSelectedItem();
        String imagePath  = imagePathField.getText().trim(); // ADDED: Get Image Path

        if (title.isEmpty() || author.isEmpty() || genre == null ||
                priceStr.isEmpty() || stockStr.isEmpty() ||
                condition == null || colorHex == null) {
            ModernDialog.showWarning(this,
                    "All fields (except Image Path) are required.",
                    "Validation");
            return;
        }

        BigDecimal price;
        int stock;
        try {
            priceStr = priceStr.replace(",", "");
            price = new BigDecimal(priceStr);
        } catch (NumberFormatException ex) {
            ModernDialog.showWarning(this,
                    "Invalid price format.",
                    "Validation");
            return;
        }

        try {
            stock = Integer.parseInt(stockStr);
        } catch (NumberFormatException ex) {
            ModernDialog.showWarning(this,
                    "Stock must be a whole number.",
                    "Validation");
            return;
        }

        if (!colorHex.startsWith("#") || colorHex.length() != 7) {
            ModernDialog.showWarning(this,
                    "Color hex must be in format #RRGGBB.",
                    "Validation");
            return;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            // ADDED: image_path to INSERT
            String sql =
                    "INSERT INTO books (store_id, title, author, price, stock, `condition`, genre, color_hex, image_path) " +
                    "VALUES (?,?,?,?,?,?,?,?,?)";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, storeId);
            pst.setString(2, title);
            pst.setString(3, author);
            pst.setBigDecimal(4, price);
            pst.setInt(5, stock);
            pst.setString(6, condition);
            pst.setString(7, genre);
            pst.setString(8, colorHex);
            pst.setString(9, imagePath.isEmpty() ? null : imagePath); // ADDED: Set param

            pst.executeUpdate();
            pst.close();
            con.close();

            ModernDialog.showSuccess(this,
                    "Book added successfully.",
                    "Book Created");
            clearForm();
            loadBooks();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error adding book: " + e.getMessage(),
                    "Error");
        }
    }

    private void updateBook() {
        if (selectedBookId == null) {
            ModernDialog.showInfo(this,
                    "Select a book from the table to update.",
                    "No Selection");
            return;
        }

        String storeName = (String) storeCombo.getSelectedItem();
        String title      = titleField.getText().trim();
        String author     = authorField.getText().trim();
        String genre      = (String) genreCombo.getSelectedItem();
        String priceStr   = priceField.getText().trim();
        String stockStr   = stockField.getText().trim();
        String condition  = (String) conditionCombo.getSelectedItem();
        String colorHex   = (String) colorHexCombo.getSelectedItem();
        String imagePath  = imagePathField.getText().trim(); // ADDED: Get Image Path

        if (storeName == null) {
            ModernDialog.showWarning(this, "Please select a store.", "Validation");
            return;
        }
        if (title.isEmpty()) {
            ModernDialog.showWarning(this, "Title is required.", "Validation");
            return;
        }
        if (priceStr.isEmpty()) {
            ModernDialog.showWarning(this, "Price is required.", "Validation");
            return;
        }

        Integer storeId = storeNameToId.get(storeName);
        if (storeId == null) {
            ModernDialog.showError(this, "Selected store not found in map.", "Error");
            return;
        }

        BigDecimal price;
        int stock = 0;

        try {
            priceStr = priceStr.replace(",", "");
            price = new BigDecimal(priceStr);
        } catch (NumberFormatException ex) {
            ModernDialog.showWarning(this, "Invalid price format.", "Validation");
            return;
        }

        if (stockStr.isEmpty()) {
            int row = booksTable.getSelectedRow();
            if (row != -1) {
                int modelRow = booksTable.convertRowIndexToModel(row);
                Object stockObj = booksModel.getValueAt(modelRow, 6);
                stock = (stockObj instanceof Number) ? ((Number) stockObj).intValue() : 0;
            }
        } else {
            try {
                stock = Integer.parseInt(stockStr);
            } catch (NumberFormatException ex) {
                ModernDialog.showWarning(this, "Stock must be a whole number.", "Validation");
                return;
            }
        }

        if (condition == null) {
            int row = booksTable.getSelectedRow();
            if (row != -1) {
                int modelRow = booksTable.convertRowIndexToModel(row);
                condition = (String) booksModel.getValueAt(modelRow, 7);
            }
        }

        if (genre == null) {
            int row = booksTable.getSelectedRow();
            if (row != -1) {
                int modelRow = booksTable.convertRowIndexToModel(row);
                genre = (String) booksModel.getValueAt(modelRow, 4);
            }
        }

        if (colorHex == null || colorHex.isEmpty()) {
             // Fallback to fetch current from DB
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection con = DriverManager.getConnection(
                        "jdbc:mysql://localhost:3306/java_users_db", "root", "");
                String fetchSql = "SELECT color_hex FROM books WHERE id = ?";
                PreparedStatement fetchPst = con.prepareStatement(fetchSql);
                fetchPst.setInt(1, selectedBookId);
                ResultSet rs = fetchPst.executeQuery();
                if (rs.next()) {
                    colorHex = rs.getString("color_hex");
                }
                rs.close();
                fetchPst.close();
                con.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            if (!colorHex.startsWith("#") || colorHex.length() != 7) {
                ModernDialog.showWarning(this, "Color hex must be in format #RRGGBB.", "Validation");
                return;
            }
        }

        // --- DO THE UPDATE ---
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            // ADDED: image_path to UPDATE
            String sql =
                    "UPDATE books SET store_id=?, title=?, author=?, price=?, stock=?, " +
                    "`condition`=?, genre=?, color_hex=?, image_path=? WHERE id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, storeId);
            pst.setString(2, title);
            pst.setString(3, author);
            pst.setBigDecimal(4, price);
            pst.setInt(5, stock);
            pst.setString(6, condition);
            pst.setString(7, genre);
            pst.setString(8, colorHex);
            pst.setString(9, imagePath.isEmpty() ? null : imagePath); // ADDED: Set param
            pst.setInt(10, selectedBookId);

            pst.executeUpdate();
            pst.close();
            con.close();

            ModernDialog.showSuccess(this,
                    "Book updated successfully.",
                    "Book Updated");
            clearForm();
            loadBooks();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error updating book: " + e.getMessage(),
                    "Error");
        }
    }

    // ADDED: Helper method to load fields not present in the main table (color + image)
    private void loadExtraBookFields(int bookId) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "SELECT color_hex, image_path FROM books WHERE id = ?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, bookId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                String colorHex = rs.getString("color_hex");
                String imagePath = rs.getString("image_path");

                if (colorHex != null) {
                    colorHexCombo.setSelectedItem(colorHex);
                } else {
                    colorHexCombo.setSelectedIndex(-1);
                }
                
                // Populate the new image path field
                imagePathField.setText(imagePath != null ? imagePath : "");
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clearForm() {
        titleField.setText("");
        authorField.setText("");
        genreCombo.setSelectedIndex(-1);
        priceField.setText("");
        stockField.setText("1");
        conditionCombo.setSelectedIndex(-1);
        colorHexCombo.setSelectedIndex(-1);
        
        // ADDED: Reset image path
        if (imagePathField != null) {
            imagePathField.setText("/login_panels/example.jpg");
        }

        selectedBookId = null;
        if (booksTable != null) {
            booksTable.clearSelection();
        }
    }

    private void deleteBook() {
        int row = booksTable.getSelectedRow();
        if (row == -1) {
            ModernDialog.showInfo(this,
                    "Select a book to delete.",
                    "No Selection");
            return;
        }

        int id = (Integer) booksModel.getValueAt(booksTable.convertRowIndexToModel(row), 0);
        boolean confirm = ModernDialog.showConfirm(this,
                "Delete selected book (ID " + id + ")?",
                "Confirm Delete");
        if (!confirm) return;

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "DELETE FROM books WHERE id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, id);
            pst.executeUpdate();
            pst.close(); con.close();

            clearForm();
            loadBooks();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error deleting book: " + e.getMessage(),
                    "Error");
        }
    }
}