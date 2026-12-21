package academy.dealradar.model;

import org.jspecify.annotations.NonNull;

public record ProviderError(
        @NonNull String providerId, @NonNull String message) {
    public ProviderError {
        if (providerId == null || providerId.isBlank()) {
            throw new IllegalArgumentException("providerId не может быть пустым");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message не может быть пустым");
        }
    }
}
