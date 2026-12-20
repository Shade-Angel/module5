package academy.dealradar.config;

import java.util.List;
import org.jspecify.annotations.NonNull;

public record AppConfig(
        int timeout,
        int retryCount,
        @NonNull String currency,
        @NonNull List<ProviderConfig> providers,
        @NonNull List<ProductConfig> products) {
    public AppConfig {
        if (timeout <= 0) {
            throw new IllegalArgumentException("timeout должен быть > 0");
        }
        if (retryCount < 0) {
            throw new IllegalArgumentException("retryCount должен быть >= 0");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency не может быть пустым");
        }
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("providers не могут быть пустым");
        }
        if (products == null || products.isEmpty()) {
            throw new IllegalArgumentException("product не могут быть пустым");
        }
    }
}
