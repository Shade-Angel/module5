package academy.dealradar.config;

import org.jspecify.annotations.NonNull;

public record ProductConfig(
    @NonNull  String id,
    long targetPrice
) {
    public ProductConfig {
        if(id == null || id.isBlank()) {
            throw new IllegalArgumentException("id у ProductConfig не может быть пустым");
        }
        if(targetPrice < 0) {
            throw new IllegalArgumentException("targetPrice у ProductConfig не можут быть отрицтельным");
        }
    }
}