package academy.dealradar.adapter;

import java.util.List;

import org.jspecify.annotations.NonNull;

import academy.dealradar.model.Offer;

public interface ProviderAdapter {
    @NonNull List<Offer> parse(
        @NonNull String providerId, 
        @NonNull  String productId,
        @NonNull String jsonResponse
    );
}
