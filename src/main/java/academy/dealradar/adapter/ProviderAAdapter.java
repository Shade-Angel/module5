package academy.dealradar.adapter;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.jspecify.annotations.NonNull;

public class ProviderAAdapter implements ProviderAdapter {
    private final ObjectMapper mapper;

    private record ProviderAResponse(
            String title, Long price, String currency, Integer deliveryDays, Boolean inStock, String link) {}

    public ProviderAAdapter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public @NonNull List<Offer> parse(
            @NonNull String providerId, @NonNull String productId, @NonNull String jsonResponse) {
        try {
            ProviderAResponse resp = mapper.readValue(jsonResponse, ProviderAResponse.class);

            if (resp == null || resp.price() == null) {
                return List.of();
            }

            if (resp.price() < 0) {
                throw new IllegalArgumentException("Неккоректная цена");
            }

            if (resp.link() == null || resp.link().isBlank()) {
                throw new IllegalArgumentException("Неккоректный url");
            }

            String currency = resp.currency() != null ? resp.currency() : "RUB";
            String title = resp.title() != null ? resp.title() : productId;
            int deliveryDays = resp.deliveryDays() != null ? resp.deliveryDays() : 0;
            boolean available = resp.inStock() != null && resp.inStock();

            return List.of(new Offer(
                    productId,
                    providerId,
                    title,
                    new Money(resp.price(), currency),
                    resp.link(),
                    available,
                    deliveryDays));
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Ошибка при парсинге в ProviderAAdapter - " + e.getMessage());
        }
    }
}
