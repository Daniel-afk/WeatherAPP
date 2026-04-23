import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class WeatherApp extends JFrame {

    private static final String API_KEY = "273bf12e1aa11f3d595e9367ccc57951";
    private static final String API_URL = "https://api.openweathermap.org/data/2.5/weather";

    private final OkHttpClient client = new OkHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JTextField locationField;
    private final JTextArea weatherArea;

    public WeatherApp() {
        setTitle("Weather App");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel locationLabel = new JLabel("Enter a location:");
        locationField = new JTextField(20);
        JButton searchButton = new JButton("Search");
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

            try {
                String url = API_URL + "?q=" + URLEncoder.encode(location, StandardCharsets.UTF_8)
                        + "&appid=" + API_KEY + "&units=metric";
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

                    String weatherString = String.format("Temperature: %.1f °C\n" +
                                    "Humidity: %d%%\n" +
                                    "Wind: %.1f m/s, %.1f°\n" +
                                    "Conditions: %s",
                            temperature, humidity, windSpeed, windDirection, description);

                    weatherArea.setText(weatherString);
                }

            } catch (IOException ex) {
                JOptionPane.showMessageDialog(WeatherApp.this,
                        "Error retrieving weather data: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static void main(String[] args) {
        new WeatherApp();
    }
}
