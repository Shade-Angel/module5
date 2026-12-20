package academy.dealradar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import academy.dealradar.adapter.ProviderAAdapter;
import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CasesTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Money отвергает отрицательную сумму и null валюту")
    void moneyValidationRejectsInvalidStates() {
        assertThatThrownBy(() -> new Money(-100, "RUB"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Цена не может быть отрицательной");

        assertThatThrownBy(() -> new Money(100, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Валюта не может быть null");
    }

    @Test
    @DisplayName("ProviderAAdapter корректно обрабатывает товар не в наличии")
    void adapterHandlesOutOfStockItem() {
        String jsonResponse = """
            {"title": "Нет в наличии", "price": 50000, "currency": "RUB", "deliveryDays": 0, "inStock": false, "link": "https://a.example/out"}
            """;
        ProviderAAdapter adapter = new ProviderAAdapter(mapper);
        List<Offer> offers = adapter.parse("provider-a", "out-of-stock", jsonResponse);

        assertThat(offers).hasSize(1);
        assertThat(offers.get(0).available()).isFalse();
    }

    @Test
    @DisplayName("ProviderAAdapter возвращает пустой список для пустого JSON объекта")
    void adapterReturnsEmptyForEmptyJson() {
        ProviderAAdapter adapter = new ProviderAAdapter(mapper);
        List<Offer> offers = adapter.parse("provider-a", "test", "{}");
        assertThat(offers).isEmpty();
    }
}
