package academy.dealradar.service;

import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;
import java.util.List;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public record ProviderResult(
        @NonNull String providerId,
        @NonNull List<Offer> offers,
        @Nullable ProviderError error) {
    public static ProviderResult ok(String providerId, List<Offer> offers) {
        return new ProviderResult(providerId, List.copyOf(offers), null);
    }

    public static ProviderResult failed(String providerId, String message) {
        return new ProviderResult(providerId, List.of(), new ProviderError(providerId, message));
    }
}
