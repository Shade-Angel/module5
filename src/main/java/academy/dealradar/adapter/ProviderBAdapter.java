package academy.dealradar.adapter;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.NonNull;

public class ProviderBAdapter implements ProviderAdapter {
    private final ObjectMapper mapper;

    private record ProviderBResponse(List<Item> items) {}

    private record Item(String name, Cost cost, Shipping shipping, Boolean available, String url) {}

    private record Cost(Long amount, String currencyCode) {}

    private record Shipping(Integer days) {}

    public ProviderBAdapter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public @NonNull List<Offer> parse(
            @NonNull String providerId, @NonNull String productId, @NonNull String jsonResponse) {
        ProviderBResponse resp = readResponse(jsonResponse);
        if (resp == null || resp.items() == null || resp.items().isEmpty()) {
            return List.of();
        }
        List<Offer> offers = new ArrayList<>();
        for (Item item : resp.items()) {
            offers.add(toOffer(item, providerId, productId));
        }
        return offers;
    }

    private ProviderBResponse readResponse(String jsonResponse) {
        try {
            return mapper.readValue(jsonResponse, ProviderBResponse.class);
        } catch (JsonProcessingException e) {
            throw new AdapterParseException("Произошла ошибка при парсинге в ProviderBAdapter - " + e.getMessage(), e);
        }
    }

    private static Offer toOffer(Item item, String providerId, String productId) {
        Cost cost = item.cost();
        if (cost == null || cost.amount() == null || cost.amount() < 0) {
            throw new IllegalArgumentException("Некорректная цена");
        }
        String url = item.url();
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Некорректный url");
        }
        String currency = cost.currencyCode() != null ? cost.currencyCode() : "RUB";
        String title = item.name() != null ? item.name() : productId;
        Shipping shipping = item.shipping();
        int days = shipping != null && shipping.days() != null ? shipping.days() : 0;
        boolean available = Boolean.TRUE.equals(item.available());
        return new Offer(productId, providerId, title, new Money(cost.amount(), currency), url, available, days);
    }
}
