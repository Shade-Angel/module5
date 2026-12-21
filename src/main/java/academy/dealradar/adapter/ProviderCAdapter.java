package academy.dealradar.adapter;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.NonNull;

public class ProviderCAdapter implements ProviderAdapter {
    private static final String RUB = "RUB";
    private final ObjectMapper mapper;

    private record ProviderCResponse(List<COffer> offers) {}

    private record COffer(
            String caption,
            @JsonProperty("price_rub_minor") Long priceRub,
            @JsonProperty("in_stock") Boolean inStock,
            @JsonProperty("delivery_days") Integer deliveryDays,
            String deeplink) {}

    public ProviderCAdapter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public @NonNull List<Offer> parse(
            @NonNull String providerId, @NonNull String productId, @NonNull String jsonResponse) {
        ProviderCResponse resp = readResponse(jsonResponse);
        if (resp == null || resp.offers() == null || resp.offers().isEmpty()) {
            return List.of();
        }
        List<Offer> offers = new ArrayList<>();
        for (COffer item : resp.offers()) {
            offers.add(toOffer(item, providerId, productId));
        }
        return offers;
    }

    private ProviderCResponse readResponse(String jsonResponse) {
        try {
            return mapper.readValue(jsonResponse, ProviderCResponse.class);
        } catch (JsonProcessingException e) {
            throw new AdapterParseException("Ошибка при парсинге в ProviderCAdapter - " + e.getMessage(), e);
        }
    }

    private static Offer toOffer(COffer item, String providerId, String productId) {
        if (item.priceRub() == null || item.priceRub() < 0) {
            throw new IllegalArgumentException("Некорректная цена");
        }
        String url = item.deeplink();
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Некорректный url");
        }
        String title = item.caption() != null ? item.caption() : productId;
        int days = item.deliveryDays() != null ? item.deliveryDays() : 0;
        boolean available = Boolean.TRUE.equals(item.inStock());
        return new Offer(productId, providerId, title, new Money(item.priceRub(), RUB), url, available, days);
    }
}
