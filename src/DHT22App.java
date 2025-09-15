import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.Random;

// Importaciones PanamaHitek
import com.panamahitek.ArduinoException;
import com.panamahitek.PanamaHitek_Arduino;

// Aplicación principal con PanamaHitek
public class DHT22App extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private LoginPanel loginPanel;
    private MainPanel controlPanel;
    private String currentUser;
    
    public DHT22App() {
        setTitle("DHT22 Control");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        
        // Inicializar base de datos
        DatabaseManager.initializeDatabase();
        
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        
        loginPanel = new LoginPanel(this);
        controlPanel = new MainPanel(this);
        
        mainPanel.add(loginPanel, "LOGIN");
        mainPanel.add(controlPanel, "MAIN");
        
        add(mainPanel);
        showLogin();
    }
    
    public void showLogin() {
        cardLayout.show(mainPanel, "LOGIN");
    }
    
    public void showMain(String user) {
        currentUser = user;
        controlPanel.setUser(user);
        cardLayout.show(mainPanel, "MAIN");
        controlPanel.start();
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeel());
            } catch (Exception e) {
                System.out.println("Look and Feel por defecto");
            }
            new DHT22App().setVisible(true);
        });
    }
}

// Gestor de Base de Datos MySQL
class DatabaseManager {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/";
    private static final String DB_NAME = "dht22_panama_hitek";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";
    
    public static void initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Crear base de datos
            Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            Statement stmt = conn.createStatement();
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            conn.close();
            
            // Crear tablas
            conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            stmt = conn.createStatement();
            
            // Tabla usuarios
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS usuarios (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(50) UNIQUE NOT NULL,
                    password VARCHAR(100) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
            
            // Usuario por defecto
            stmt.executeUpdate("INSERT IGNORE INTO usuarios (username, password) VALUES ('panama', 'hitek')");
            stmt.executeUpdate("INSERT IGNORE INTO usuarios (username, password) VALUES ('admin', '1234')");
            
            // Tabla sensor
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS lecturas_sensor (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    usuario VARCHAR(50),
                    temperatura DECIMAL(5,2),
                    humedad DECIMAL(5,2),
                    fecha_hora TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (usuario) REFERENCES usuarios(username)
                )
            """);
            
            // Tabla LEDs
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS historial_leds (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    usuario VARCHAR(50),
                    led_numero INT,
                    estado VARCHAR(10),
                    fecha_hora TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (usuario) REFERENCES usuarios(username)
                )
            """);
            
            stmt.close();
            conn.close();
            System.out.println("Base de datos inicializada");
            
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, 
                "Error de Base de Datos\n" +
                "Verifica que XAMPP esté ejecutándose\n" +
                "Error: " + e.getMessage(),
                "Error BD", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    public static boolean authenticateUser(String username, String password) {
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT * FROM usuarios WHERE username = ? AND password = ?"
            );
            stmt.setString(1, username);
            stmt.setString(2, password);
            
            ResultSet rs = stmt.executeQuery();
            boolean exists = rs.next();
            
            rs.close();
            stmt.close();
            conn.close();
            
            return exists;
            
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public static boolean createUser(String username, String password) {
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO usuarios (username, password) VALUES (?, ?)"
            );
            stmt.setString(1, username);
            stmt.setString(2, password);
            
            int rowsAffected = stmt.executeUpdate();
            
            stmt.close();
            conn.close();
            
            return rowsAffected > 0;
            
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public static void saveSensorReading(String usuario, double temperatura, double humedad) {
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO lecturas_sensor (usuario, temperatura, humedad) VALUES (?, ?, ?)"
            );
            stmt.setString(1, usuario);
            stmt.setDouble(2, temperatura);
            stmt.setDouble(3, humedad);
            
            stmt.executeUpdate();
            
            stmt.close();
            conn.close();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public static void saveLedAction(String usuario, int ledNumero, String estado) {
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO historial_leds (usuario, led_numero, estado) VALUES (?, ?, ?)"
            );
            stmt.setString(1, usuario);
            stmt.setInt(2, ledNumero);
            stmt.setString(3, estado);
            
            stmt.executeUpdate();
            
            stmt.close();
            conn.close();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public static DefaultTableModel getSensorHistory() {
        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("ID");
        model.addColumn("Usuario");
        model.addColumn("Temperatura (°C)");
        model.addColumn("Humedad (%)");
        model.addColumn("Fecha y Hora");
        
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(
                "SELECT * FROM lecturas_sensor ORDER BY fecha_hora DESC LIMIT 30"
            );
            
            while (rs.next()) {
                Object[] row = {
                    rs.getInt("id"),
                    rs.getString("usuario"),
                    rs.getDouble("temperatura"),
                    rs.getDouble("humedad"),
                    rs.getTimestamp("fecha_hora")
                };
                model.addRow(row);
            }
            
            rs.close();
            stmt.close();
            conn.close();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return model;
    }
    
    public static DefaultTableModel getLedHistory() {
        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("ID");
        model.addColumn("Usuario");
        model.addColumn("LED");
        model.addColumn("Estado");
        model.addColumn("Fecha y Hora");
        
        try {
            Connection conn = DriverManager.getConnection(DB_URL + DB_NAME, DB_USER, DB_PASSWORD);
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(
                "SELECT * FROM historial_leds ORDER BY fecha_hora DESC LIMIT 30"
            );
            
            while (rs.next()) {
                Object[] row = {
                    rs.getInt("id"),
                    rs.getString("usuario"),
                    "LED " + rs.getInt("led_numero"),
                    rs.getString("estado"),
                    rs.getTimestamp("fecha_hora")
                };
                model.addRow(row);
            }
            
            rs.close();
            stmt.close();
            conn.close();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return model;
    }
}

// Panel de Login con estilo Panamá Hitek
class LoginPanel extends JPanel {
    private JTextField userField;
    private JPasswordField passField;
    private DHT22App app;
    
    public LoginPanel(DHT22App app) {
        this.app = app;
        setLayout(new GridBagLayout());
        setBackground(new Color(45, 52, 54));
        createUI();
    }
    
    private void createUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        
        // Título principal
        JLabel title = new JLabel("Control de led y sensor DHT22");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(new Color(255, 184, 0));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        add(title, gbc);
        
        // Subtítulo
        JLabel subtitle = new JLabel("Sistema de Monitoreo y Control ");
        subtitle.setFont(new Font("Arial", Font.ITALIC, 14));
        subtitle.setForeground(new Color(116, 185, 255));
        gbc.gridy = 1;
        add(subtitle, gbc);
        
        // Panel de login
        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBackground(new Color(99, 110, 114));
        loginPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createRaisedBevelBorder(),
            new EmptyBorder(25, 25, 25, 25)));
        
        GridBagConstraints lgbc = new GridBagConstraints();
        lgbc.insets = new Insets(8, 8, 8, 8);
        
        // Usuario
        JLabel userLabel = new JLabel("Usuario:");
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(new Font("Arial", Font.BOLD, 14));
        lgbc.gridx = 0; lgbc.gridy = 0;
        loginPanel.add(userLabel, lgbc);
        
        userField = new JTextField(15);
        userField.setFont(new Font("Arial", Font.PLAIN, 14));
        userField.setText("panama");
        lgbc.gridx = 1;
        loginPanel.add(userField, lgbc);
        
        // Contraseña
        JLabel passLabel = new JLabel("Contraseña:");
        passLabel.setForeground(Color.WHITE);
        passLabel.setFont(new Font("Arial", Font.BOLD, 14));
        lgbc.gridx = 0; lgbc.gridy = 1;
        loginPanel.add(passLabel, lgbc);
        
        passField = new JPasswordField(15);
        passField.setFont(new Font("Arial", Font.PLAIN, 14));
        passField.setText("hitek");
        lgbc.gridx = 1;
        loginPanel.add(passField, lgbc);
        
        // Panel de botones
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        buttonPanel.setBackground(new Color(99, 110, 114));
        
        JButton loginBtn = new JButton("ENTRAR");
        styleButton(loginBtn, new Color(46, 213, 115), Color.WHITE);
        loginBtn.addActionListener(e -> login());
        
        JButton regBtn = new JButton("NUEVO USUARIO");
        styleButton(regBtn, new Color(0, 123, 255), Color.WHITE);
        regBtn.addActionListener(e -> showRegister());
        
        buttonPanel.add(loginBtn);
        buttonPanel.add(regBtn);
        
        lgbc.gridx = 0; lgbc.gridy = 2; lgbc.gridwidth = 2;
        lgbc.insets = new Insets(20, 8, 8, 8);
        loginPanel.add(buttonPanel, lgbc);
        
        gbc.gridy = 2; gbc.gridwidth = 1;
        gbc.insets = new Insets(20, 10, 10, 10);
        add(loginPanel, gbc);
        
        
        // Enter para login
        passField.addActionListener(e -> login());
    }
    
    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(140, 35));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
    
    private void login() {
        String user = userField.getText().trim();
        String pass = new String(passField.getPassword());
        
        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Ingresa usuario y contraseña", 
                "Campos Vacíos", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        if (DatabaseManager.authenticateUser(user, pass)) {
            app.showMain(user);
            userField.setText("");
            passField.setText("");
        } else {
            JOptionPane.showMessageDialog(this, 
                "Usuario o contraseña incorrectos", 
                "Error Login", 
                JOptionPane.ERROR_MESSAGE);
            passField.setText("");
        }
    }
    
    private void showRegister() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), 
            "Nuevo Usuario", true);
        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(new Color(45, 52, 54));
        
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(45, 52, 54));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        
        // Título
        JLabel titleLabel = new JLabel("Crear Nuevo Usuario");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(new Color(255, 184, 0));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(titleLabel, gbc);
        
        // Campos
        JLabel userLabel = new JLabel("Usuario:");
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(new Font("Arial", Font.BOLD, 12));
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        panel.add(userLabel, gbc);
        
        JTextField newUserField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(newUserField, gbc);
        
        JLabel passLabel = new JLabel("Contraseña:");
        passLabel.setForeground(Color.WHITE);
        passLabel.setFont(new Font("Arial", Font.BOLD, 12));
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(passLabel, gbc);
        
        JPasswordField newPassField = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(newPassField, gbc);
        
        JLabel confirmLabel = new JLabel("Confirmar:");
        confirmLabel.setForeground(Color.WHITE);
        confirmLabel.setFont(new Font("Arial", Font.BOLD, 12));
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(confirmLabel, gbc);
        
        JPasswordField confirmField = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(confirmField, gbc);
        
        // Botones
        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.setBackground(new Color(45, 52, 54));
        
        JButton createBtn = new JButton("CREAR");
        styleButton(createBtn, new Color(46, 213, 115), Color.WHITE);
        
        JButton cancelBtn = new JButton("CANCELAR");
        styleButton(cancelBtn, new Color(235, 59, 90), Color.WHITE);
        
        createBtn.addActionListener(e -> {
            String newUser = newUserField.getText().trim();
            String newPass = new String(newPassField.getPassword());
            String confirm = new String(confirmField.getPassword());
            
            if (newUser.isEmpty() || newPass.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Todos los campos son obligatorios", 
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (!newPass.equals(confirm)) {
                JOptionPane.showMessageDialog(dialog, "Las contraseñas no coinciden", 
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (newUser.length() < 3 || newPass.length() < 3) {
                JOptionPane.showMessageDialog(dialog, "Mínimo 3 caracteres", 
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (DatabaseManager.createUser(newUser, newPass)) {
                JOptionPane.showMessageDialog(dialog, "Usuario creado: " + newUser, 
                    "Panamá Hitek - Éxito", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "Error: Usuario ya existe", 
                    "Panamá Hitek - Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> dialog.dispose());
        
        btnPanel.add(createBtn);
        btnPanel.add(cancelBtn);
        
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 10, 10, 10);
        panel.add(btnPanel, gbc);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
}

// Panel Principal con PanamaHitek Arduino
class MainPanel extends JPanel {
    private DHT22App app;
    private String currentUser;
    private JLabel tempLabel, humLabel, userLabel, connectionLabel;
    private JProgressBar tempBar, humBar;
    private JToggleButton[] ledButtons = new JToggleButton[3];
    private Timer sensorTimer;
    private Random random = new Random(); // Para simulación cuando no esté conectado
    private DecimalFormat df = new DecimalFormat("0.0");
    private boolean[] ledStates = {false, false, false};
    private int saveCounter = 0;
    
    // PanamaHitek Arduino
    private PanamaHitek_Arduino arduino;
    private boolean arduinoConnected = false;
    private String comPort = "COM3"; // Cambiar según tu puerto
    
    public MainPanel(DHT22App app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(new Color(45, 52, 54));
        createUI();
        initArduino();
    }
    
    private void initArduino() {
        try {
            arduino = new PanamaHitek_Arduino();
            arduino.arduinoRXTX(comPort, 9600, 1000);
            arduinoConnected = true;
            connectionLabel.setText("ESP32 Conectado - " + comPort);
            connectionLabel.setForeground(new Color(46, 213, 115));
            System.out.println("ESP32 conectado en " + comPort);
            
        } catch (Exception e) {
            arduinoConnected = false;
            connectionLabel.setText("ESP32 Desconectado - Modo Simulación");
            connectionLabel.setForeground(new Color(235, 59, 90));
            System.out.println("ESP32 no conectado, usando simulación: " + e.getMessage());
            
            // Mostrar diálogo para cambiar puerto
            showConnectionDialog();
        }
    }
    
    private void showConnectionDialog() {
        String[] ports = {"COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9", "COM10"};
        String selectedPort = (String) JOptionPane.showInputDialog(
            this,
            "Selecciona el puerto del ESP32:",
            "Conexión Arduino",
            JOptionPane.QUESTION_MESSAGE,
            null,
            ports,
            comPort
        );
        
        if (selectedPort != null) {
            comPort = selectedPort;
            initArduino();
        }
    }
    
    public void setUser(String user) {
        currentUser = user;
        userLabel.setText("👤" + user);
    }
    
    private void createUI() {
        // Panel superior
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(99, 110, 114));
        topPanel.setBorder(new EmptyBorder(12, 15, 12, 15));
        
        JLabel title = new JLabel("CONTROL DE LED Y SENSOR DHT22");
        title.setFont(new Font("Arial", Font.BOLD, 18));
        title.setForeground(new Color(255, 184, 0));
        
        userLabel = new JLabel("Usuario");
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(new Font("Arial", Font.BOLD, 12));
        
        connectionLabel = new JLabel("Conectando...");
        connectionLabel.setForeground(new Color(255, 159, 67));
        connectionLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftPanel.setBackground(new Color(99, 110, 114));
        leftPanel.add(title);
        leftPanel.add(Box.createHorizontalStrut(15));
        leftPanel.add(userLabel);
        leftPanel.add(Box.createHorizontalStrut(10));
        leftPanel.add(connectionLabel);
        
        JPanel rightPanel = new JPanel(new FlowLayout());
        rightPanel.setBackground(new Color(99, 110, 114));
        
        JButton reconnectBtn = new JButton("RECONECTAR");
        styleButton(reconnectBtn, new Color(255, 159, 67), Color.WHITE);
        reconnectBtn.addActionListener(e -> showConnectionDialog());
        
        JButton historyBtn = new JButton("HISTORIAL");
        styleButton(historyBtn, new Color(116, 185, 255), Color.WHITE);
        historyBtn.addActionListener(e -> showHistory());
        
        JButton exitBtn = new JButton("SALIR");
        styleButton(exitBtn, new Color(235, 59, 90), Color.WHITE);
        exitBtn.addActionListener(e -> { stop(); app.showLogin(); });
        
        rightPanel.add(reconnectBtn);
        rightPanel.add(historyBtn);
        rightPanel.add(exitBtn);
        
        topPanel.add(leftPanel, BorderLayout.WEST);
        topPanel.add(rightPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);
        
        // Panel central
        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 15, 15));
        centerPanel.setBackground(new Color(45, 52, 54));
        centerPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        centerPanel.add(createSensorPanel());
        centerPanel.add(createLedPanel());
        
        add(centerPanel, BorderLayout.CENTER);
    }
    
    private JPanel createSensorPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(99, 110, 114));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(255, 184, 0), 2),
            "SENSOR DHT22",
            0, 0, new Font("Arial", Font.BOLD, 14), Color.WHITE));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        
        // Temperatura
        JLabel tempIcon = new JLabel("🌡️");
        tempIcon.setFont(new Font("Arial", Font.BOLD, 28));
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(tempIcon, gbc);
        
        JLabel tempText = new JLabel("Temperatura:");
        tempText.setFont(new Font("Arial", Font.BOLD, 14));
        tempText.setForeground(Color.WHITE);
        gbc.gridx = 1;
        panel.add(tempText, gbc);
        
        tempLabel = new JLabel("-- °C");
        tempLabel.setFont(new Font("Arial", Font.BOLD, 20));
        tempLabel.setForeground(new Color(255, 107, 107));
        gbc.gridx = 2;
        panel.add(tempLabel, gbc);
        
        tempBar = new JProgressBar(0, 50);
        tempBar.setStringPainted(true);
        tempBar.setPreferredSize(new Dimension(220, 28));
        tempBar.setBackground(new Color(45, 52, 54));
        tempBar.setForeground(new Color(255, 107, 107));
        gbc.gridx = 3;
        panel.add(tempBar, gbc);
        
        // Humedad
        JLabel humIcon = new JLabel("💧");
        humIcon.setFont(new Font("Arial", Font.BOLD, 28));
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(humIcon, gbc);
        
        JLabel humText = new JLabel("Humedad:");
        humText.setFont(new Font("Arial", Font.BOLD, 14));
        humText.setForeground(Color.WHITE);
        gbc.gridx = 1;
        panel.add(humText, gbc);
        
        humLabel = new JLabel("-- %");
        humLabel.setFont(new Font("Arial", Font.BOLD, 20));
        humLabel.setForeground(new Color(116, 185, 255));
        gbc.gridx = 2;
        panel.add(humLabel, gbc);
        
        humBar = new JProgressBar(0, 100);
        humBar.setStringPainted(true);
        humBar.setPreferredSize(new Dimension(220, 28));
        humBar.setBackground(new Color(45, 52, 54));
        humBar.setForeground(new Color(116, 185, 255));
        gbc.gridx = 3;
        panel.add(humBar, gbc);
        
        return panel;
    }
    
    private JPanel createLedPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 15));
        panel.setBackground(new Color(99, 110, 114));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(255, 184, 0), 2),
            "CONTROL LEDS",
            0, 0, new Font("Arial", Font.BOLD, 14), Color.WHITE));
        
        Color[] ledColors = {
            new Color(255, 107, 107),  // Rojo
            new Color(123, 237, 159),  // Verde  
            new Color(116, 185, 255)   // Azul
        };
        
        Color[] ledOffColors = {
            new Color(139, 0, 0),      // Rojo oscuro
            new Color(0, 100, 0),      // Verde oscuro
            new Color(0, 0, 139)       // Azul oscuro
        };
        
        String[] ledNames = {"LED 1", "LED 2", "LED 3"};
        
        for (int i = 0; i < 3; i++) {
            final int ledIndex = i;
            ledButtons[i] = new JToggleButton("<html><center>" + ledNames[i] + "<br/>OFF</center></html>");
            ledButtons[i].setPreferredSize(new Dimension(130, 70));
            ledButtons[i].setFont(new Font("Arial", Font.BOLD, 12));
            ledButtons[i].setForeground(Color.WHITE);
            ledButtons[i].setBackground(ledOffColors[i]);
            ledButtons[i].setFocusPainted(false);
            ledButtons[i].setBorder(BorderFactory.createRaisedBevelBorder());
            ledButtons[i].setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            final int index = i;
            ledButtons[i].addActionListener(e -> toggleLed(index, ledColors[index], ledOffColors[index], ledNames[index]));
            panel.add(ledButtons[i]);
        }
        
        return panel;
    }
    
    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Arial", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(110, 32));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
    
    private void toggleLed(int index, Color onColor, Color offColor, String ledName) {
        ledStates[index] = !ledStates[index];
        boolean newState = ledStates[index];
        
        // Actualizar interfaz
        if (newState) {
            ledButtons[index].setText("<html><center>" + ledName + "<br/>ON</center></html>");
            ledButtons[index].setBackground(onColor);
        } else {
            ledButtons[index].setText("<html><center>" + ledName + "<br/>OFF</center></html>");
            ledButtons[index].setBackground(offColor);
        }
        
        // Enviar comando al ESP32
        if (arduinoConnected) {
            try {
                String command = "LED" + (index + 1) + ":" + (newState ? "1" : "0");
                arduino.sendData(command);
                System.out.println("Enviado a ESP32: " + command);
                
                // Leer respuesta del ESP32
                Timer responseTimer = new Timer(500, e -> {
                    try {
                        String response = arduino.receiveData();
                        if (response != null && !response.trim().isEmpty()) {
                            System.out.println("Respuesta ESP32: " + response);
                        }
                    } catch (Exception ex) {
                        System.out.println("️ Error leyendo respuesta: " + ex.getMessage());
                    }
                });
                responseTimer.setRepeats(false);
                responseTimer.start();
                
            } catch (ArduinoException e) {
                System.out.println("Error enviando a ESP32: " + e.getMessage());
                arduinoConnected = false;
                connectionLabel.setText("ESP32 Desconectado");
                connectionLabel.setForeground(new Color(235, 59, 90));
            }
        } else {
            System.out.println(" Simulación: " + ledName + " -> " + (newState ? "ON" : "OFF"));
        }
        
        // Guardar en base de datos
        DatabaseManager.saveLedAction(currentUser, index + 1, newState ? "ENCENDIDO" : "APAGADO");
        
        // Notificación
        String status = arduinoConnected ? "ESP32" : "Simulación";
        String message = "💡 " + ledName + " " + (newState ? "ENCENDIDO" : "APAGADO") + "\n🔧 " + status;
        
        // Timer para cerrar mensaje automáticamente
        Timer msgTimer = new Timer(2000, e -> {
            // El mensaje se cierra solo
        });
        msgTimer.setRepeats(false);
        msgTimer.start();
        
        JOptionPane.showMessageDialog(this, message, "Control LED", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    public void start() {
        sensorTimer = new Timer(2500, e -> updateSensor());
        sensorTimer.start();
        updateSensor();
    }
    
    public void stop() {
        if (sensorTimer != null) sensorTimer.stop();
        if (arduino != null) {
            try {
                arduino.killArduinoConnection();
            } catch (ArduinoException e) {
                System.out.println("Error cerrando conexión Arduino: " + e.getMessage());
            }
        }
    }
    
    private void updateSensor() {
        double temp = 0, hum = 0;
        
        // Leer datos del ESP32
        if (arduinoConnected) {
            try {
                arduino.sendData("READ_DHT22");
                
                // Esperar respuesta
                Timer readTimer = new Timer(300, e -> {
                    try {
                        String data = arduino.receiveData();
                        if (data != null && data.contains(":")) {
                            // Formato esperado: "TEMP:25.3,HUM:60.2"
                            String[] parts = data.split(",");
                            if (parts.length == 2) {
                                double tempRead = Double.parseDouble(parts[0].split(":")[1]);
                                double humRead = Double.parseDouble(parts[1].split(":")[1]);
                                updateSensorDisplay(tempRead, humRead, true);
                                return;
                            }
                        }
                    } catch (Exception ex) {
                        System.out.println("Error procesando datos DHT22: " + ex.getMessage());
                    }
                    
                    // Si falla, usar simulación
                    simulateSensor();
                });
                readTimer.setRepeats(false);
                readTimer.start();
                
            } catch (ArduinoException e) {
                System.out.println("Error comunicación ESP32: " + e.getMessage());
                arduinoConnected = false;
                connectionLabel.setText("ESP32 Desconectado - Modo Simulación");
                connectionLabel.setForeground(new Color(235, 59, 90));
                simulateSensor();
            }
        } else {
            simulateSensor();
        }
    }
    
    private void simulateSensor() {
        // Generar datos simulados realistas
        double temp = 23 + random.nextGaussian() * 3;
        temp = Math.max(18, Math.min(32, temp));
        
        double hum = 55 + random.nextGaussian() * 12;
        hum = Math.max(35, Math.min(75, hum));
        
        updateSensorDisplay(temp, hum, false);
    }
    
    private void updateSensorDisplay(double temp, double hum, boolean fromESP32) {
        // Actualizar etiquetas
        tempLabel.setText(df.format(temp) + " °C");
        humLabel.setText(df.format(hum) + " %");
        
        // Actualizar barras de progreso
        tempBar.setValue((int) temp);
        tempBar.setString(df.format(temp) + "°C" + (fromESP32 ? " 📡" : " 🔄"));
        
        humBar.setValue((int) hum);
        humBar.setString(df.format(hum) + "%" + (fromESP32 ? " 📡" : " 🔄"));
        
        // Colores dinámicos según valores
        if (temp > 28) {
            tempBar.setForeground(new Color(255, 107, 107)); // Rojo caliente
            tempLabel.setForeground(new Color(255, 107, 107));
        } else if (temp < 20) {
            tempBar.setForeground(new Color(116, 185, 255)); // Azul frío
            tempLabel.setForeground(new Color(116, 185, 255));
        } else {
            tempBar.setForeground(new Color(123, 237, 159)); // Verde normal
            tempLabel.setForeground(new Color(123, 237, 159));
        }
        
        if (hum > 70) {
            humBar.setForeground(new Color(116, 185, 255)); // Azul húmedo
            humLabel.setForeground(new Color(116, 185, 255));
        } else if (hum < 40) {
            humBar.setForeground(new Color(255, 107, 107)); // Rojo seco
            humLabel.setForeground(new Color(255, 107, 107));
        } else {
            humBar.setForeground(new Color(123, 237, 159)); // Verde normal
            humLabel.setForeground(new Color(123, 237, 159));
        }
        
        // Guardar en base de datos cada 4 lecturas
        saveCounter++;
        if (saveCounter >= 4) {
            DatabaseManager.saveSensorReading(currentUser, temp, hum);
            saveCounter = 0;
            System.out.println("Guardado en BD: " + df.format(temp) + "°C, " + 
                             df.format(hum) + "% - Usuario: " + currentUser);
        }
    }
    
    private void showHistory() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), 
            " Historial", true);
        dialog.setSize(900, 650);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(new Color(45, 52, 54));
        
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(new Color(45, 52, 54));
        tabs.setForeground(Color.WHITE);
        tabs.setFont(new Font("Arial", Font.BOLD, 12));
        
        // Pestaña Sensor
        JPanel sensorPanel = new JPanel(new BorderLayout());
        sensorPanel.setBackground(new Color(45, 52, 54));
        sensorPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        
        JLabel sensorTitle = new JLabel("Historial Sensor DHT22");
        sensorTitle.setFont(new Font("Arial", Font.BOLD, 16));
        sensorTitle.setForeground(new Color(255, 184, 0));
        sensorTitle.setBorder(new EmptyBorder(0, 0, 10, 0));
        sensorPanel.add(sensorTitle, BorderLayout.NORTH);
        
        JTable sensorTable = new JTable(DatabaseManager.getSensorHistory());
        sensorTable.setBackground(new Color(99, 110, 114));
        sensorTable.setForeground(Color.WHITE);
        sensorTable.setFont(new Font("Arial", Font.PLAIN, 11));
        sensorTable.getTableHeader().setBackground(new Color(45, 52, 54));
        sensorTable.getTableHeader().setForeground(new Color(255, 184, 0));
        sensorTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        sensorTable.setRowHeight(25);
        sensorTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        
        JScrollPane sensorScrollPane = new JScrollPane(sensorTable);
        sensorScrollPane.setPreferredSize(new Dimension(850, 300));
        sensorScrollPane.getViewport().setBackground(new Color(99, 110, 114));
        sensorPanel.add(sensorScrollPane, BorderLayout.CENTER);
        
        // Pestaña LEDs
        JPanel ledPanel = new JPanel(new BorderLayout());
        ledPanel.setBackground(new Color(45, 52, 54));
        ledPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        
        JLabel ledTitle = new JLabel("Historial Control LEDs");
        ledTitle.setFont(new Font("Arial", Font.BOLD, 16));
        ledTitle.setForeground(new Color(255, 184, 0));
        ledTitle.setBorder(new EmptyBorder(0, 0, 10, 0));
        ledPanel.add(ledTitle, BorderLayout.NORTH);
        
        JTable ledTable = new JTable(DatabaseManager.getLedHistory());
        ledTable.setBackground(new Color(99, 110, 114));
        ledTable.setForeground(Color.WHITE);
        ledTable.setFont(new Font("Arial", Font.PLAIN, 11));
        ledTable.getTableHeader().setBackground(new Color(45, 52, 54));
        ledTable.getTableHeader().setForeground(new Color(255, 184, 0));
        ledTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        ledTable.setRowHeight(25);
        ledTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        
        JScrollPane ledScrollPane = new JScrollPane(ledTable);
        ledScrollPane.setPreferredSize(new Dimension(850, 300));
        ledScrollPane.getViewport().setBackground(new Color(99, 110, 114));
        ledPanel.add(ledScrollPane, BorderLayout.CENTER);
        
        // Agregar pestañas
        tabs.addTab("🌡️ Sensor DHT22", sensorPanel);
        tabs.addTab("💡 Control LEDs", ledPanel);
        
        // Panel de botones
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.setBackground(new Color(45, 52, 54));
        
        JButton refreshButton = new JButton("ACTUALIZAR DATOS");
        styleButton(refreshButton, new Color(255, 159, 67), Color.WHITE);
        refreshButton.setPreferredSize(new Dimension(150, 35));
        refreshButton.addActionListener(e -> {
            sensorTable.setModel(DatabaseManager.getSensorHistory());
            ledTable.setModel(DatabaseManager.getLedHistory());
            JOptionPane.showMessageDialog(dialog, "Datos actualizados correctamente", 
                "Panamá Hitek - Actualizado", JOptionPane.INFORMATION_MESSAGE);
        });
        
        JButton exportButton = new JButton("EXPORTAR");
        styleButton(exportButton, new Color(116, 185, 255), Color.WHITE);
        exportButton.addActionListener(e -> {
            JOptionPane.showMessageDialog(dialog, "Función de exportación en desarrollo\nContacta", 
                "Próximamente", JOptionPane.INFORMATION_MESSAGE);
        });
        
        JButton closeButton = new JButton("CERRAR");
        styleButton(closeButton, new Color(235, 59, 90), Color.WHITE);
        closeButton.addActionListener(e -> dialog.dispose());
        
        buttonPanel.add(refreshButton);
        buttonPanel.add(Box.createHorizontalStrut(10));
        buttonPanel.add(exportButton);
        buttonPanel.add(Box.createHorizontalStrut(10));
        buttonPanel.add(closeButton);
        
        // Panel principal del diálogo
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(45, 52, 54));
        mainPanel.add(tabs, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        dialog.add(mainPanel);
        dialog.setVisible(true);
    }
}