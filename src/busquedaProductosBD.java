import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class busquedaProductosBD {

    private static final String DB_URL = System.getenv("DB_URL_MYSQL");
    private static final String USER = System.getenv("DB_USER_MYSQL");
    private static final String PASS = System.getenv("DB_PASSWORD_MYSQL");

    // Componentes de la UI
    private JTextField searchField;
    private JButton searchButton;
    private JList<Product> resultsList;
    private DefaultListModel<Product> resultsListModel;
    private JList<Product> selectedItemsList;
    private DefaultListModel<Product> selectedItemsListModel;
    private JLabel totalLabel;

    // Conexión a la base de datos
    private Connection connection;

    /**
     * Clase interna para representar un producto.
     * Usar un objeto en el modelo de la lista hace que el código sea más legible.
     */
    private static class Product {
        private final String name;
        private final double price;

        public Product(String name, double price) {
            this.name = name;
            this.price = price;
        }

        public double getPrice() {
            return price;
        }

        @Override
        public String toString() {
            return String.format("%s - $%.2f", name, price);
        }
    }

    public busquedaProductosBD() {
        try {
            connectToDatabase();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(null,
                    "Error al conectar con la base de datos: " + ex.getMessage(),
                    "Error de Conexión", JOptionPane.ERROR_MESSAGE);
            return;
        }

        createAndShowGUI();
    }

    private void connectToDatabase() throws SQLException {
        try {
            // Asegurarse de que el driver de MySQL esté cargado
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(DB_URL, USER, PASS);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver no encontrado", e);
        }
    }

    private void createAndShowGUI() {
        JFrame frame = new JFrame("Búsqueda de Productos");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);

        // Paneles y Layouts
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchField = new JTextField();
        searchButton = new JButton("Buscar");
        searchPanel.add(new JLabel("Nombre del Producto: "), BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchButton, BorderLayout.EAST);

        // Listas
        JSplitPane listSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        listSplitPane.setResizeWeight(0.5);

        resultsListModel = new DefaultListModel<>();
        resultsList = new JList<>(resultsListModel);
        resultsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane resultsScrollPane = new JScrollPane(resultsList);
        resultsScrollPane.setBorder(BorderFactory.createTitledBorder("Resultados de Búsqueda"));

        selectedItemsListModel = new DefaultListModel<>();
        selectedItemsList = new JList<>(selectedItemsListModel);
        JScrollPane selectedScrollPane = new JScrollPane(selectedItemsList);
        selectedScrollPane.setBorder(BorderFactory.createTitledBorder("Productos Seleccionados"));

        listSplitPane.setLeftComponent(resultsScrollPane);
        listSplitPane.setRightComponent(selectedScrollPane);

        // Panel inferior para el total
        JPanel totalPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(new Font("Arial", Font.BOLD, 20));
        totalPanel.add(totalLabel);

        mainPanel.add(searchPanel, BorderLayout.NORTH);
        mainPanel.add(listSplitPane, BorderLayout.CENTER);
        mainPanel.add(totalPanel, BorderLayout.SOUTH);

        // Lógica de Eventos
        searchButton.addActionListener(e -> searchProducts());
        searchField.addActionListener(e -> searchProducts()); // Permite buscar con la tecla Enter

        resultsList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) { // Un solo clic
                    Product selectedProduct = resultsList.getSelectedValue();
                    if (selectedProduct != null) {
                        selectedItemsListModel.addElement(selectedProduct);
                        updateTotal();
                    }
                }
            }
        });

        frame.setContentPane(mainPanel);
        frame.setVisible(true);
    }

    private void searchProducts() {
        String searchText = searchField.getText();
        if (searchText.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Por favor, ingrese un nombre para buscar.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Usar SwingWorker para realizar la búsqueda en segundo plano
        new SwingWorker<List<Product>, Void>() {
            @Override
            protected List<Product> doInBackground() throws Exception {
                // Simular una búsqueda en la base de datos
                String query = "SELECT nombre, precio FROM productos WHERE nombre LIKE ?";
                try (PreparedStatement statement = connection.prepareStatement(query)) {
                    statement.setString(1, "%" + searchText + "%");
                    ResultSet rs = statement.executeQuery();
                    List<Product> products = new ArrayList<>();
                    while (rs.next()) {
                        products.add(new Product(rs.getString("nombre"), rs.getDouble("precio")));
                    }
                    return products;
                }
            }

            @Override
            protected void done() {
                try {
                    List<Product> foundProducts = get();
                    resultsListModel.clear();
                    if (foundProducts.isEmpty()) {
                        resultsListModel.addElement(new Product("No se encontraron resultados", 0));
                    } else {
                        for (Product product : foundProducts) {
                            resultsListModel.addElement(product);
                        }
                    }
                } catch (InterruptedException | ExecutionException e) {
                    JOptionPane.showMessageDialog(null,
                            "Error durante la búsqueda: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void updateTotal() {
        double total = 0.0;
        for (int i = 0; i < selectedItemsListModel.size(); i++) {
            total += selectedItemsListModel.getElementAt(i).getPrice();
        }
        totalLabel.setText(String.format("Total: $%.2f", total));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(busquedaProductosBD::new);
    }
}
