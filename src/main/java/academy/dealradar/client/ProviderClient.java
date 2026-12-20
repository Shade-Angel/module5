package academy.dealradar.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.jspecify.annotations.NonNull;

public class ProviderClient {
    private final HttpClient httpClient;
    private final int timeout;

    public ProviderClient(int timeout) {
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeout))
                .build();
    }

    public @NonNull String fetch(@NonNull String url, @NonNull String productId) throws Exception {
        String separator = url.contains("?") ? "&" : "?";
        String fullUrl = url + separator + "product=" + productId;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create((fullUrl)))
                .timeout((Duration.ofMillis(timeout)))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new RuntimeException("HTTP ошибка " + response.statusCode());
        }
        return response.body();
    }
}
