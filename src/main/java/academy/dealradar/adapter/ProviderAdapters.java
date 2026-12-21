package academy.dealradar.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.function.Function;

public final class ProviderAdapters {
    private static final Map<String, Function<ObjectMapper, ProviderAdapter>> REGISTRY = Map.of(
            "provider-a", ProviderAAdapter::new,
            "provider-b", ProviderBAdapter::new,
            "provider-c", ProviderCAdapter::new);

    private ProviderAdapters() {}

    public static ProviderAdapter forProvider(String providerId, ObjectMapper mapper) {
        Function<ObjectMapper, ProviderAdapter> factory = REGISTRY.get(providerId);
        if (factory == null) {
            throw new IllegalArgumentException("неизвестный провайдер - " + providerId);
        }
        return factory.apply(mapper);
    }
}
