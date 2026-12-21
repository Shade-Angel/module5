package academy.dealradar.service;

import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;
import java.util.List;
import org.jspecify.annotations.NonNull;

public record SearchResult(
        @NonNull String productId,
        @NonNull List<Offer> offers,
        @NonNull List<ProviderError> providerErr) {}
