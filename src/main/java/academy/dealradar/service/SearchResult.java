package academy.dealradar.service;

import java.util.List;

import org.jspecify.annotations.NonNull;

import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;

public record SearchResult(
    @NonNull String productId,
    @NonNull List<Offer> offers,
    @NonNull List<ProviderError> providerErr
) {}
