package academy.dealradar.adapter;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.NonNull;

public class ProviderAAdapter implements ProviderAdapter {
    private final ObjectMapper mapper;

    public ProviderAAdapter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public @NonNull List<Offer> parse(
            @NonNull String providerId, @NonNull String productId, @NonNull String jsonResponse) {
        try {
            JsonNode root = mapper.readTree(jsonResponse);
            if (root.isMissingNode() || root.isNull() || root.isEmpty()) {
                return List.of();
            }

            if (!root.has("price") || root.get("price").asLong(-1) < 0) {
                throw new IllegalArgumentException("Некорректная цена");
            }

            long priceMinor = root.get("price").asLong();
            String currency = root.has("currency") ? root.get("currency").asText("RUB") : "RUB";
            String title = root.has("title") ? root.get("title").asText(productId) : productId;
            int deliveryDays =
                    root.has("deliveryDays") ? root.get("deliveryDays").asInt(0) : 0;
            boolean available = root.has("inStock") && root.get("inStock").asBoolean();
            String url = root.has("link") ? root.get("link").asText("") : "";

            if (url.isBlank()) {
                throw new IllegalArgumentException("URL некорректен");
            }

            List<Offer> offers = new ArrayList<>();
            offers.add(new Offer(
                    productId, providerId, title, new Money(priceMinor, currency), url, available, deliveryDays));
            return offers;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при парсинге в ProviderAAdapter - " + e.getMessage());
        }
    }
}
