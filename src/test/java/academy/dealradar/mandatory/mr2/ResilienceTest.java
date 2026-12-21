package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.model.Offer;
import academy.dealradar.service.DealRadarService;
import academy.dealradar.service.SearchResult;
import academy.dealradar.support.CliRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: устойчивость к отказам партнёров. */
@DisplayName("MR2. Устойчивость")
class ResilienceTest {
    private static final String OFFER_A_JSON = "{\"title\":\"Наушники X (a)\",\"price\":749000,\"currency\":\"RUB\","
            + "\"deliveryDays\":2,\"inStock\":true,\"link\":\"https://partner-a.example/headphones-x\"}";

    private final ObjectMapper mapper = new ObjectMapper();

    private static ProviderConfig provider(String base, String letter, String mode) {
        String suffix = mode.isEmpty() ? "" : "?mode=" + mode;
        return new ProviderConfig("provider-" + letter, base + "/provider-" + letter + "/offers" + suffix);
    }

    private static AppConfig config(int timeout, int retryCount, List<ProviderConfig> providers) {
        return new AppConfig(timeout, retryCount, "RUB", providers, List.of(new ProductConfig("headphones-x", 700000)));
    }

    @Test
    @DisplayName("Долгий ответ обрывается по timeout, остальные провайдеры обработаны")
    void slowProviderIsTimedOut() throws IOException {
        HttpServer server = MockPartnerServer.start(0);
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            AppConfig config = config(
                    800, 0, List.of(provider(base, "a", "slow"), provider(base, "b", ""), provider(base, "c", "")));

            SearchResult result = new DealRadarService(config, mapper).search("headphones-x");

            assertThat(result.offers())
                    .extracting(Offer::providerId)
                    .containsExactlyInAnyOrder("provider-b", "provider-c");
            assertThat(result.providerErr()).hasSize(1);
            assertThat(result.providerErr().get(0).providerId()).isEqualTo("provider-a");
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Retry: первый ответ 500, второй 200 — оффер попадает в результат")
    void retryRecoversFromServerError() throws IOException {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/provider-a/offers", exchange -> {
            int call = calls.incrementAndGet();
            int status = call == 1 ? 500 : 200;
            byte[] body = (call == 1 ? "{\"error\":\"boom\"}" : OFFER_A_JSON).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            AppConfig config = config(2000, 2, List.of(provider(base, "a", "")));

            SearchResult result = new DealRadarService(config, mapper).search("headphones-x");

            assertThat(result.providerErr()).isEmpty();
            assertThat(result.offers()).hasSize(1);
            assertThat(result.offers().get(0).providerId()).isEqualTo("provider-a");
            assertThat(calls.get()).isEqualTo(2);
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Ошибка 429 не теряется и попадает в отчёт")
    void tooManyRequestsIsReported() throws IOException {
        HttpServer server = MockPartnerServer.start(0);
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            AppConfig config = config(2000, 1, List.of(provider(base, "a", "429")));

            SearchResult result = new DealRadarService(config, mapper).search("headphones-x");

            assertThat(result.offers()).isEmpty();
            assertThat(result.providerErr()).hasSize(1);
            assertThat(result.providerErr().get(0).message()).contains("429");
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Деградация: A и C работают, B отвечает 500 — запуск успешен")
    void partialDegradationStillSucceeds(@TempDir Path tempDir) throws IOException {
        HttpServer server = MockPartnerServer.start(0);
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            String configJson = """
                    {"timeout":2000,"retryCount":0,"currency":"RUB",
                     "providers":[
                       {"id":"provider-a","url":"%s/provider-a/offers"},
                       {"id":"provider-b","url":"%s/provider-b/offers?mode=500"},
                       {"id":"provider-c","url":"%s/provider-c/offers"}],
                     "products":[{"id":"headphones-x","targetPrice":700000}]}
                    """.formatted(base, base, base);
            Path configPath = tempDir.resolve("config.json");
            Files.writeString(configPath, configJson);

            var result = CliRunner.run("--config", configPath.toString(), "--product", "headphones-x");

            assertThat(result.exitCode()).as("%s", result).isZero();
            assertThat(result.stdout())
                    .contains("Всё прошло хорошо")
                    .contains("Всё прошло хорошо")
                    .contains("Ошибка HTTP ошибка 500 в provider-b")
                    .contains("Лучшее предложение provider-c - Наушники X (c)");
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Провайдеры опрашиваются параллельно, а не по очереди")
    void providersAreQueriedInParallel() throws IOException {
        HttpServer server = MockPartnerServer.start(0);
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            AppConfig config = config(
                    1000,
                    0,
                    List.of(provider(base, "a", "slow"), provider(base, "b", "slow"), provider(base, "c", "slow")));

            long startNanos = System.nanoTime();
            SearchResult result = new DealRadarService(config, mapper).search("headphones-x");
            long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000;

            assertThat(result.providerErr()).hasSize(3);
            assertThat(result.offers()).isEmpty();
            assertThat(elapsedMillis)
                    .as("Параллельный опрос занимает ~timeout, последовательный был бы ~3×timeout")
                    .isLessThan(2500L);
        } finally {
            server.stop(0);
        }
    }
}
