import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class WeatherApp extends JFrame {

    private static final String API_URL = "https://api.openweathermap.org/data/2.5/weather";

    private final String apiKey;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JTextField locationField;
    private final JTextArea weatherArea;
    private final JButton searchButton;

    public WeatherApp(String apiKey) {
        this.apiKey = apiKey;

        setTitle("Weather App");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel locationLabel = new JLabel("Enter a location:");
        locationField = new JTextField(20);
        searchButton = new JButton("Search");
        searchButton.addActionListener(new SearchButtonListener());

        JPanel inputPanel = new JPanel();
        inputPanel.add(locationLabel);
        inputPanel.add(locationField);
        inputPanel.add(searchButton);

        JLabel weatherLabel = new JLabel("Current weather:");
        weatherArea = new JTextArea(10, 30);
        weatherArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(weatherArea);

        JPanel weatherPanel = new JPanel();
        weatherPanel.add(weatherLabel);
        weatherPanel.add(scrollPane);

        setLayout(new BorderLayout());
        add(inputPanel, BorderLayout.NORTH);
        add(weatherPanel, BorderLayout.CENTER);
        setVisible(true);
    }

    private class SearchButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String location = locationField.getText().trim();

            if (location.isEmpty()) {
                JOptionPane.showMessageDialog(WeatherApp.this,
                        "Please enter a location",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            searchButton.setEnabled(false);
            weatherArea.setText("Loading...");

            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    String url = API_URL + "?q=" + URLEncoder.encode(location, StandardCharsets.UTF_8)
                            + "&appid=" + apiKey + "&units=metric";
                    Request request = new Request.Builder()
                            .url(url)
                            .build();

                    try (Response response = client.newCall(request).execute()) {
                        ResponseBody body = response.body();
                        if (body == null) {
                            throw new IOException("Empty response from server");
                        }
                        String responseData = body.string();

                        JsonNode jsonNode = objectMapper.readTree(responseData);

                        if (!response.isSuccessful()) {
                            JsonNode messageNode = jsonNode.get("message");
                            String message = (messageNode != null) ? messageNode.asText() : "HTTP " + response.code();
                            throw new IOException(message);
                        }

                        JsonNode mainNode = jsonNode.get("main");
                        JsonNode windNode = jsonNode.get("wind");
                        JsonNode weatherArray = jsonNode.get("weather");

                        if (mainNode == null || windNode == null || weatherArray == null
                                || !weatherArray.isArray() || weatherArray.size() == 0) {
                            throw new IOException("Unexpected response format from weather service");
                        }

                        double temperature = mainNode.get("temp").asDouble();
                        int humidity = mainNode.get("humidity").asInt();
                        double windSpeed = windNode.get("speed").asDouble();
                        double windDirection = windNode.get("deg").asDouble();
                        String description = weatherArray.get(0).get("description").asText();

                        return String.format("Temperature: %.1f °C\n" +
                                        "Humidity: %d%%\n" +
                                        "Wind: %.1f m/s, %.1f°\n" +
                                        "Conditions: %s",
                                temperature, humidity, windSpeed, windDirection, description);
                    }
                }

                @Override
                protected void done() {
                    searchButton.setEnabled(true);
                    try {
                        weatherArea.setText(get());
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        JOptionPane.showMessageDialog(WeatherApp.this,
                                "Error retrieving weather data: " + cause.getMessage(),
                                "Error",
                                JOptionPane.ERROR_MESSAGE);
                        weatherArea.setText("");
                    }
                }
            }.execute();
        }
    }

    private static String loadApiKey() {
        String key = System.getenv("OPENWEATHER_API_KEY");
        if (key != null && !key.isBlank()) {
            return key;
        }

        File propsFile = new File("weather.properties");
        if (propsFile.exists()) {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(propsFile)) {
                props.load(fis);
                key = props.getProperty("api.key");
                if (key != null && !key.isBlank()) {
                    return key.trim();
                }
            } catch (IOException e) {
                // fall through to error
            }
        }

        return null;
    }

    public static void main(String[] args) {
        String apiKey = loadApiKey();
        if (apiKey == null) {
            JOptionPane.showMessageDialog(null,
                    "No API key found.\n\nSet the OPENWEATHER_API_KEY environment variable,\n" +
                    "or create a weather.properties file with:\n  api.key=your_key_here",
                    "Configuration Error",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        new WeatherApp(apiKey);
    }
}
