package academy.dealradar.mandatory.mr1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import academy.dealradar.adapter.ProviderAAdapter;
import academy.dealradar.config.AppConfig;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: конфиг и первый провайдер. */
@DisplayName("MR1. Конфиг и один провайдер")
class ConfigAndProviderTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Пустой список товаров или провайдеров отклоняется")
    void emptyProductsOrProvidersAreRejected() {
        String json = """
            {"timeout": 2000, "retryCount": 2, "currency": "RUB", "providers": [], "products": [{"id": "t", "targetPrice": 100}]}
            """;
        assertThatThrownBy(() -> mapper.readValue(json, AppConfig.class))
                .hasRootCauseInstanceOf(IllegalArgumentException.class) // <-- ИСПРАВЛЕНО для Jackson
                .hasMessageContaining("providers не могут быть пустым");
    }

    @Test
    @DisplayName("timeout <= 0 и retryCount < 0 отклоняются")
    void invalidTimeoutOrRetryIsRejected() {
        String jsonTimeout = """
            {"timeout": 0, "retryCount": 2, "currency": "RUB", "providers": [{"id": "a", "url": "http://t"}], "products": [{"id": "t", "targetPrice": 100}]}
            """;
        assertThatThrownBy(() -> mapper.readValue(jsonTimeout, AppConfig.class))
                .hasRootCauseInstanceOf(IllegalArgumentException.class) // <-- ИСПРАВЛЕНО
                .hasMessageContaining("timeout должен быть > 0");

        String jsonRetry = """
            {"timeout": 2000, "retryCount": -1, "currency": "RUB", "providers": [{"id": "a", "url": "http://t"}], "products": [{"id": "t", "targetPrice": 100}]}
            """;
        assertThatThrownBy(() -> mapper.readValue(jsonRetry, AppConfig.class))
                .hasRootCauseInstanceOf(IllegalArgumentException.class) // <-- ИСПРАВЛЕНО
                .hasMessageContaining("retryCount должен быть >= 0");
    }

    @Test
    @DisplayName("Отрицательная цена и пустая валюта отклоняются")
    void invalidMoneyIsRejected() {
        String json = """
            {"timeout": 2000, "retryCount": 2, "currency": "", "providers": [{"id": "a", "url": "http://t"}], "products": [{"id": "t", "targetPrice": 100}]}
            """;
        assertThatThrownBy(() -> mapper.readValue(json, AppConfig.class))
                .hasRootCauseInstanceOf(IllegalArgumentException.class) // <-- ИСПРАВЛЕНО
                .hasMessageContaining("currency не может быть пустым");
    }

    @Test
    @DisplayName("Запрос к одному провайдеру выполняется, ответ превращается в Offer")
    void singleProviderResponseBecomesOffer() {
        String jsonResponse = """
            {"title": "Наушники Apple (a)", "price": 749000, "currency": "RUB", "deliveryDays": 2, "inStock": true, "link": "https://a.example/x"}
            """;
        ProviderAAdapter adapter = new ProviderAAdapter(mapper);
        List<Offer> offers = adapter.parse("provider-a", "headphones-x", jsonResponse);

        assertThat(offers).hasSize(1);
        Offer offer = offers.get(0);
        assertThat(offer.price().amount()).isEqualTo(749000L);
        assertThat(offer.available()).isTrue();
    }
}
