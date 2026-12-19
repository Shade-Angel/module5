package academy.dealradar.config;

import org.jspecify.annotations.NonNull;

public record ProviderConfig(
    @NonNull  String id,
    @NonNull  String url
) {
    public  ProviderConfig {
        if(id == null || id.isBlank()) {
            throw new IllegalArgumentException("id у ProviderConfig не может быть пустым");
        }
        if(url == null || url.isBlank()) {
            throw new IllegalArgumentException("url у ProviderConfig  не может быть пустым");
        }
    }
}
