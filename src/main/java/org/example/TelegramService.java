package org.example;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class TelegramService {

    private final String botToken;
    private final String chatId;

    private final HttpClient httpClient;

    public TelegramService() {

        this.botToken = System.getenv("TELEGRAM_BOT_TOKEN");
        this.chatId = System.getenv("TELEGRAM_CHAT_ID");

        if (botToken == null || botToken.isBlank()) {
            throw new IllegalStateException(
                    "TELEGRAM_BOT_TOKEN environment variable is missing."
            );
        }

        if (chatId == null || chatId.isBlank()) {
            throw new IllegalStateException(
                    "TELEGRAM_CHAT_ID environment variable is missing."
            );
        }

        this.httpClient = HttpClient.newHttpClient();
    }

    public boolean sendMessage(String message) {

        try {

            String url = "https://api.telegram.org/bot"
                    + botToken
                    + "/sendMessage";

            String requestBody =
                    "chat_id=" + encode(chatId)
                            + "&text=" + encode(message);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header(
                            "Content-Type",
                            "application/x-www-form-urlencoded"
                    )
                    .POST(
                            HttpRequest.BodyPublishers.ofString(requestBody)
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200
                    && response.body().replaceAll("\\s+", "")
                    .contains("\"ok\":true")) {

                System.out.println("Telegram notification sent!");
                return true;
            }

            System.out.println(
                    "Telegram notification failed: " + response.body()
            );

            return false;

        } catch (Exception e) {

            System.out.println(
                    "Error sending Telegram notification: " + e.getMessage()
            );

            return false;
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}