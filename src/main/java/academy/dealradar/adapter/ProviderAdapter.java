package academy.dealradar.adapter;

import academy.dealradar.model.Offer;
import java.util.List;
import org.jspecify.annotations.NonNull;

public interface ProviderAdapter {
    @NonNull
    List<Offer> parse(@NonNull String providerId, @NonNull String productId, @NonNull String jsonResponse);
}
