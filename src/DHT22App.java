import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.DecimalFormat;
import java.util.Random;

// Clase principal de la aplicación
public class DHT22App extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private LoginPanel loginPanel;
    private MainControlPanel controlPanel;
    
    public DHT22App() {
        setTitle("Control DHT22 y LEDs");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 500);
        setLocationRelativeTo(null);
        setResizable(false);
        
        // Configurar CardLayout para cambiar entre paneles
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        
        // Crear paneles
        loginPanel = new LoginPanel(this);
        controlPanel = new MainControlPanel(this);
        
        // Agregar paneles al CardLayout
        mainPanel.add(loginPanel, "LOGIN");
        mainPanel.add(controlPanel, "CONTROL");
        
        add(mainPanel);
        
        // Mostrar panel de login inicialmente
        showLogin();
    }
    
    public void showLogin() {
        cardLayout.show(mainPanel, "LOGIN");
    }
    
    public void showMainControl() {
        cardLayout.show(mainPanel, "CONTROL");
        controlPanel.startSensorReading(); // Iniciar simulación del sensor
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeel());
                } catch (Exception e) {
                    e.printStackTrace();
                }
                new DHT22App().setVisible(true);
            }
        });
    }
}

// Panel de Login
class LoginPanel extends JPanel {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private DHT22App parentApp;
    
    public LoginPanel(DHT22App parentApp) {
        this.parentApp = parentApp;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new GridBagLayout());
        setBackground(new Color(240, 248, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        
        // Título
        JLabel titleLabel = new JLabel("Sistema de Control DHT22");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(new Color(70, 130, 180));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 20, 30, 20);
        add(titleLabel, gbc);
        
        // Panel de login
        JPanel loginFormPanel = new JPanel(new GridBagLayout());
        loginFormPanel.setBackground(Color.WHITE);
        loginFormPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createRaisedBevelBorder(),
            new EmptyBorder(30, 30, 30, 30)
        ));
        
        GridBagConstraints formGbc = new GridBagConstraints();
        
        // Usuario
        JLabel userLabel = new JLabel("Usuario:");
        userLabel.setFont(new Font("Arial", Font.BOLD, 14));
        formGbc.gridx = 0;
        formGbc.gridy = 0;
        formGbc.anchor = GridBagConstraints.WEST;
        formGbc.insets = new Insets(5, 5, 5, 10);
        loginFormPanel.add(userLabel, formGbc);
        
        usernameField = new JTextField(15);
        usernameField.setFont(new Font("Arial", Font.PLAIN, 14));
        usernameField.setText("admin"); // Usuario por defecto
        formGbc.gridx = 1;
        formGbc.insets = new Insets(5, 0, 5, 5);
        loginFormPanel.add(usernameField, formGbc);
        
        // Contraseña
        JLabel passLabel = new JLabel("Contraseña:");
        passLabel.setFont(new Font("Arial", Font.BOLD, 14));
        formGbc.gridx = 0;
        formGbc.gridy = 1;
        formGbc.insets = new Insets(5, 5, 5, 10);
        loginFormPanel.add(passLabel, formGbc);
        
        passwordField = new JPasswordField(15);
        passwordField.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordField.setText("1234"); // Contraseña por defecto
        formGbc.gridx = 1;
        formGbc.insets = new Insets(5, 0, 5, 5);
        loginFormPanel.add(passwordField, formGbc);
        
        // Botón de login
        loginButton = new JButton("Iniciar Sesion");
        loginButton.setFont(new Font("Arial", Font.BOLD, 14));
        loginButton.setBackground(new Color(70, 130, 180));
        loginButton.setForeground(Color.WHITE);
        loginButton.setPreferredSize(new Dimension(140, 35));
        loginButton.addActionListener(new LoginActionListener());
        formGbc.gridx = 0;
        formGbc.gridy = 2;
        formGbc.gridwidth = 2;
        formGbc.insets = new Insets(20, 5, 5, 5);
        formGbc.anchor = GridBagConstraints.CENTER;
        loginFormPanel.add(loginButton, formGbc);
        
        // Agregar panel de formulario al panel principal
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.insets = new Insets(0, 50, 50, 50);
        add(loginFormPanel, gbc);
        
        // Información de acceso
        JLabel infoLabel = new JLabel("<html><center>Usuario: admin<br/>Contraseña: 1234</center></html>");
        infoLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        infoLabel.setForeground(Color.GRAY);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 20, 20, 20);
        add(infoLabel, gbc);
        
        // Enter para login
        passwordField.addActionListener(new LoginActionListener());
    }
    
    private class LoginActionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());
            
            if (username.equals("admin") && password.equals("1234")) {
                parentApp.showMainControl();
            } else {
                JOptionPane.showMessageDialog(LoginPanel.this, 
                    "Usuario o contraseña incorrectos", 
                    "Error de autenticacion", 
                    JOptionPane.ERROR_MESSAGE);
                passwordField.setText("");
            }
        }
    }
}

// Panel Principal de Control
class MainControlPanel extends JPanel {
    private DHT22App parentApp;
    private JLabel temperatureLabel;
    private JLabel humidityLabel;
    private JProgressBar temperatureBar;
    private JProgressBar humidityBar;
    private JToggleButton led1Button, led2Button, led3Button;
    private Timer sensorTimer;
    private Random random = new Random();
    private DecimalFormat df = new DecimalFormat("0.0");
    
    // Estado de los LEDs
    private boolean led1State = false;
    private boolean led2State = false;
    private boolean led3State = false;
    
    public MainControlPanel(DHT22App parentApp) {
        this.parentApp = parentApp;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        
        // Panel superior con título y logout
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(70, 130, 180));
        topPanel.setBorder(new EmptyBorder(10, 15, 10, 15));
        
        JLabel titleLabel = new JLabel("Control de Circuito DHT22");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(Color.WHITE);
        
        JButton logoutButton = new JButton("Cerrar Sesion");
        logoutButton.setBackground(new Color(220, 20, 60));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopSensorReading();
                parentApp.showLogin();
            }
        });
        
        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(logoutButton, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);
        
        // Panel central
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(new Color(245, 245, 245));
        centerPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        
        // Panel del sensor DHT22
        JPanel sensorPanel = createSensorPanel();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 20, 0);
        centerPanel.add(sensorPanel, gbc);
        
        // Panel de control de LEDs
        JPanel ledPanel = createLEDControlPanel();
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerPanel.add(ledPanel, gbc);
        
        add(centerPanel, BorderLayout.CENTER);
    }
    
    private JPanel createSensorPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Sensor DHT22"),
            new EmptyBorder(15, 15, 15, 15)
        ));
        
        GridBagConstraints gbc = new GridBagConstraints();
        
        // Temperatura
        JLabel tempIcon = new JLabel("[TEMP]");
        tempIcon.setFont(new Font("Arial", Font.BOLD, 16));
        tempIcon.setForeground(Color.RED);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(5, 5, 5, 10);
        panel.add(tempIcon, gbc);
        
        JLabel tempLabelText = new JLabel("Temperatura:");
        tempLabelText.setFont(new Font("Arial", Font.BOLD, 14));
        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(tempLabelText, gbc);
        
        temperatureLabel = new JLabel("-- °C");
        temperatureLabel.setFont(new Font("Arial", Font.BOLD, 16));
        temperatureLabel.setForeground(new Color(255, 69, 0));
        gbc.gridx = 2;
        gbc.insets = new Insets(5, 20, 5, 5);
        panel.add(temperatureLabel, gbc);
        
        temperatureBar = new JProgressBar(0, 50);
        temperatureBar.setStringPainted(true);
        temperatureBar.setString("");
        temperatureBar.setPreferredSize(new Dimension(200, 20));
        gbc.gridx = 3;
        gbc.insets = new Insets(5, 10, 5, 5);
        panel.add(temperatureBar, gbc);
        
        // Humedad
        JLabel humIcon = new JLabel("[HUM]");
        humIcon.setFont(new Font("Arial", Font.BOLD, 16));
        humIcon.setForeground(Color.BLUE);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.insets = new Insets(5, 5, 5, 10);
        panel.add(humIcon, gbc);
        
        JLabel humLabelText = new JLabel("Humedad:");
        humLabelText.setFont(new Font("Arial", Font.BOLD, 14));
        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 5, 5);
        panel.add(humLabelText, gbc);
        
        humidityLabel = new JLabel("-- %");
        humidityLabel.setFont(new Font("Arial", Font.BOLD, 16));
        humidityLabel.setForeground(new Color(30, 144, 255));
        gbc.gridx = 2;
        gbc.insets = new Insets(5, 20, 5, 5);
        panel.add(humidityLabel, gbc);
        
        humidityBar = new JProgressBar(0, 100);
        humidityBar.setStringPainted(true);
        humidityBar.setString("");
        humidityBar.setPreferredSize(new Dimension(200, 20));
        gbc.gridx = 3;
        gbc.insets = new Insets(5, 10, 5, 5);
        panel.add(humidityBar, gbc);
        
        return panel;
    }
    
    private JPanel createLEDControlPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Control de LEDs"),
            new EmptyBorder(20, 20, 20, 20)
        ));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 15, 10, 15);
        
        // LED 1 - Rojo
        led1Button = createLEDButton("LED 1", Color.RED, new Color(139, 0, 0));
        led1Button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleLED(1);
            }
        });
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(led1Button, gbc);
        
        // LED 2 - Verde
        led2Button = createLEDButton("LED 2", Color.GREEN, new Color(0, 100, 0));
        led2Button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleLED(2);
            }
        });
        gbc.gridx = 1;
        panel.add(led2Button, gbc);
        
        // LED 3 - Azul
        led3Button = createLEDButton("LED 3", Color.BLUE, new Color(0, 0, 139));
        led3Button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleLED(3);
            }
        });
        gbc.gridx = 2;
        panel.add(led3Button, gbc);
        
        return panel;
    }
    
    private JToggleButton createLEDButton(String text, final Color onColor, final Color offColor) {
        final JToggleButton button = new JToggleButton("<html><center>" + text + "<br/>OFF</center></html>");
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(100, 80));
        button.setBackground(offColor);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createRaisedBevelBorder());
        
        // Cambiar apariencia según el estado
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (button.isSelected()) {
                    button.setText("<html><center>" + text + "<br/>ON</center></html>");
                    button.setBackground(onColor);
                } else {
                    button.setText("<html><center>" + text + "<br/>OFF</center></html>");
                    button.setBackground(offColor);
                }
            }
        });
        
        return button;
    }
    
    private void toggleLED(int ledNumber) {
        boolean newState = false;
        String ledName = "";
        
        switch (ledNumber) {
            case 1:
                led1State = !led1State;
                newState = led1State;
                ledName = "LED 1";
                break;
            case 2:
                led2State = !led2State;
                newState = led2State;
                ledName = "LED 2";
                break;
            case 3:
                led3State = !led3State;
                newState = led3State;
                ledName = "LED 3";
                break;
        }
        
        // Aquí se enviaría el comando al circuito real
        System.out.println(ledName + " -> " + (newState ? "ENCENDIDO" : "APAGADO"));
        
        // Mostrar notificación
        String message = ledName + " " + (newState ? "encendido" : "apagado");
        JOptionPane.showMessageDialog(this, message, "Estado LED", JOptionPane.INFORMATION_MESSAGE);
    }
    
    public void startSensorReading() {
        // Simular lectura del sensor DHT22 cada 2 segundos
        sensorTimer = new Timer(2000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateSensorData();
            }
        });
        sensorTimer.start();
        updateSensorData(); // Primera lectura inmediata
    }
    
    public void stopSensorReading() {
        if (sensorTimer != null) {
            sensorTimer.stop();
        }
    }
    
    private void updateSensorData() {
        // Simular datos del sensor DHT22
        double temperature = 20 + random.nextGaussian() * 5; // Temperatura entre 15-25°C aprox
        temperature = Math.max(0, Math.min(50, temperature)); // Limitar rango
        
        double humidity = 50 + random.nextGaussian() * 15; // Humedad entre 35-65% aprox
        humidity = Math.max(0, Math.min(100, humidity)); // Limitar rango
        
        // Actualizar interfaz
        temperatureLabel.setText(df.format(temperature) + " °C");
        humidityLabel.setText(df.format(humidity) + " %");
        
        temperatureBar.setValue((int) temperature);
        temperatureBar.setString(df.format(temperature) + "°C");
        
        humidityBar.setValue((int) humidity);
        humidityBar.setString(df.format(humidity) + "%");
        
        // Cambiar color de las barras según el valor
        if (temperature > 30) {
            temperatureBar.setForeground(Color.RED);
        } else if (temperature < 15) {
            temperatureBar.setForeground(Color.BLUE);
        } else {
            temperatureBar.setForeground(Color.GREEN);
        }
        
        if (humidity > 70) {
            humidityBar.setForeground(Color.BLUE);
        } else if (humidity < 30) {
            humidityBar.setForeground(Color.RED);
        } else {
            humidityBar.setForeground(Color.GREEN);
        }
    }
}