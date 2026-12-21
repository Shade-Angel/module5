package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.adapter.ProviderAAdapter;
import academy.dealradar.adapter.ProviderBAdapter;
import academy.dealradar.adapter.ProviderCAdapter;
import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.model.Offer;
import academy.dealradar.service.DealRadarService;
import academy.dealradar.service.SearchResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: адаптеры под три формата партнёров. */
@DisplayName("MR2. Адаптеры форматов")
class AdapterTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Формат провайдера A превращается в Offer")
    void adapterAProducesOffer() {
        String json = """
                {"title":"Наушники X (a)","price":749000,"currency":"RUB","deliveryDays":2,"inStock":true,"link":"https://partner-a.example/headphones-x"}
                """;
        List<Offer> offers = new ProviderAAdapter(mapper).parse("provider-a", "headphones-x", json);

        assertThat(offers).hasSize(1);
        Offer offer = offers.get(0);
        assertThat(offer.productId()).isEqualTo("headphones-x");
        assertThat(offer.providerId()).isEqualTo("provider-a");
        assertThat(offer.title()).isEqualTo("Наушники X (a)");
        assertThat(offer.price().amount()).isEqualTo(749000L);
        assertThat(offer.price().currency()).isEqualTo("RUB");
        assertThat(offer.deliveryDays()).isEqualTo(2);
        assertThat(offer.available()).isTrue();
        assertThat(offer.url()).isEqualTo("https://partner-a.example/headphones-x");
    }

    @Test
    @DisplayName("Формат провайдера B превращается в Offer")
    void adapterBProducesOffer() {
        String json = """
                {"items":[{"name":"Наушники X (b)","cost":{"amount":739000,"currencyCode":"RUB"},"shipping":{"days":5},"available":true,"url":"https://partner-b.example/headphones-x"}]}
                """;
        List<Offer> offers = new ProviderBAdapter(mapper).parse("provider-b", "headphones-x", json);

        assertThat(offers).hasSize(1);
        Offer offer = offers.get(0);
        assertThat(offer.providerId()).isEqualTo("provider-b");
        assertThat(offer.title()).isEqualTo("Наушники X (b)");
        assertThat(offer.price().amount()).isEqualTo(739000L);
        assertThat(offer.price().currency()).isEqualTo("RUB");
        assertThat(offer.deliveryDays()).isEqualTo(5);
        assertThat(offer.available()).isTrue();
        assertThat(offer.url()).isEqualTo("https://partner-b.example/headphones-x");
    }

    @Test
    @DisplayName("Формат провайдера C превращается в Offer")
    void adapterCProducesOffer() {
        String json = """
                {"offers":[{"caption":"Наушники X (c)","price_rub_minor":739000,"in_stock":true,"delivery_days":3,"deeplink":"https://partner-c.example/headphones-x"}]}
                """;
        List<Offer> offers = new ProviderCAdapter(mapper).parse("provider-c", "headphones-x", json);

        assertThat(offers).hasSize(1);
        Offer offer = offers.get(0);
        assertThat(offer.providerId()).isEqualTo("provider-c");
        assertThat(offer.title()).isEqualTo("Наушники X (c)");
        assertThat(offer.price().amount()).isEqualTo(739000L);
        assertThat(offer.price().currency()).isEqualTo("RUB");
        assertThat(offer.deliveryDays()).isEqualTo(3);
        assertThat(offer.available()).isTrue();
        assertThat(offer.url()).isEqualTo("https://partner-c.example/headphones-x");
    }

    @Test
    @DisplayName("Битый JSON от провайдера не роняет программу")
    void invalidJsonDoesNotCrash() throws IOException {
        HttpServer server = MockPartnerServer.start(0);
        try {
            String base = "http://localhost:" + server.getAddress().getPort();
            AppConfig config = new AppConfig(
                    2000,
                    0,
                    "RUB",
                    List.of(
                            new ProviderConfig("provider-a", base + "/provider-a/offers?mode=invalid-json"),
                            new ProviderConfig("provider-b", base + "/provider-b/offers"),
                            new ProviderConfig("provider-c", base + "/provider-c/offers")),
                    List.of(new ProductConfig("headphones-x", 700000)));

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
}
