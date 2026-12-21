package academy.dealradar;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.model.OfferSelector;
import academy.dealradar.service.DealRadarService;
import academy.dealradar.service.SearchResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FilterCurrTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;
    private String base;

    @BeforeEach
    void startServer() throws IOException {
        server = MockPartnerServer.start(0);
        base = "http://localhost:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private AppConfig fullConfig() {
        return new AppConfig(
                2000,
                1,
                "RUB",
                List.of(
                        new ProviderConfig("provider-a", base + "/provider-a/offers"),
                        new ProviderConfig("provider-b", base + "/provider-b/offers"),
                        new ProviderConfig("provider-c", base + "/provider-c/offers")),
                List.of(new ProductConfig("headphones-x", 700000)));
    }

    @Test
    @DisplayName("тест проверяет что побеждает католог с самой быстрой доставкой")
    void headphonesTieResolvedByDelivery() {
        SearchResult result = new DealRadarService(fullConfig(), mapper).search("headphones-x");
        Offer best = OfferSelector.best(result.offers(), "RUB").orElseThrow();
        assertThat(best.providerId()).isEqualTo("provider-c");
        assertThat(best.price().amount()).isEqualTo(739000L);
    }

    @Test
    @DisplayName("Каталог если у c нет наличия -побеждает b")
    void laptopUnavailableAtC() {
        SearchResult result = new DealRadarService(fullConfig(), mapper).search("laptop-pro");
        Offer best = OfferSelector.best(result.offers(), "RUB").orElseThrow();
        assertThat(best.providerId()).isEqualTo("provider-b");
    }

    @Test
    @DisplayName("Если Каталоги a и b равны полностью - побеждает a по имени")
    void coffeeFullTieResolvedByProviderId() {
        SearchResult result = new DealRadarService(fullConfig(), mapper).search("coffee-machine");
        Offer best = OfferSelector.best(result.offers(), "RUB").orElseThrow();
        assertThat(best.providerId()).isEqualTo("provider-a");
    }

    @Test
    @DisplayName("Офферы в чужой валюте не участвуют в выборе")
    void foreignCurrencyIsIgnored() {
        Offer usd = new Offer("p", "provider-x", "Дешёвый USD", new Money(100, "USD"), "https://x", true, 0);
        Offer rub = new Offer("p", "provider-y", "Дорогой RUB", new Money(500, "RUB"), "https://y", true, 9);
        assertThat(OfferSelector.best(List.of(usd, rub), "RUB").orElseThrow().providerId())
                .isEqualTo("provider-y");
        assertThat(OfferSelector.best(List.of(), "RUB")).isEmpty();
    }

    @Test
    @DisplayName("Пустой ответ провайдера офферов нормально")
    void emptyResponseIsNotError() {
        AppConfig config = new AppConfig(
                2000,
                0,
                "RUB",
                List.of(new ProviderConfig("provider-b", base + "/provider-b/offers?mode=empty")),
                List.of(new ProductConfig("headphones-x", 700000)));
        SearchResult result = new DealRadarService(config, mapper).search("headphones-x");
        assertThat(result.offers()).isEmpty();
        assertThat(result.providerErr()).isEmpty();
    }
}
