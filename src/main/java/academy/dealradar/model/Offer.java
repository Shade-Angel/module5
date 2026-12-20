package academy.dealradar.model;

import org.jspecify.annotations.NonNull;

public record Offer(
        @NonNull String productId,
        @NonNull String providerId,
        @NonNull String title,
        @NonNull Money price,
        @NonNull String url,
        boolean available,
        int deliveryDays) {
    public Offer {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId не можут быть пустым");
        }
        if (providerId == null || providerId.isBlank()) {
            throw new IllegalArgumentException("providerId не можут быть пустым");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title не можут быть пустым");
        }
        if (price == null) {
            throw new IllegalArgumentException("price не можут быть пустым");
        }
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("url не можут быть пустым");
        }
        if (deliveryDays < 0) {
            throw new IllegalArgumentException("diliveryDays не можут быть пустым");
        }
    }
}
