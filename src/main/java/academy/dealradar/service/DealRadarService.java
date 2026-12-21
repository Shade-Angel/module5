package academy.dealradar.service;

import academy.dealradar.adapter.AdapterParseException;
import academy.dealradar.adapter.ProviderAdapter;
import academy.dealradar.adapter.ProviderAdapters;
import academy.dealradar.client.ProviderClient;
import academy.dealradar.client.RetryClient;
import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.jspecify.annotations.Nullable;

public final class DealRadarService {
    private final AppConfig config;
    private final ObjectMapper mapper;
    private final RetryClient client;

    public DealRadarService(AppConfig config, ObjectMapper mapper) {
        this.config = config;
        this.mapper = mapper;
        this.client = new RetryClient(new ProviderClient(config.timeout()), config.retryCount());
    }

    public SearchResult search(String productId) {
        List<Offer> offers = new ArrayList<>();
        List<ProviderError> errors = new ArrayList<>();
        for (ProviderResult result : fetchAll(productId)) {
            offers.addAll(result.offers());
            ProviderError error = result.error();
            if (error != null) {
                errors.add(error);
            }
        }
        return new SearchResult(productId, List.copyOf(offers), List.copyOf(errors));
    }

    private List<ProviderResult> fetchAll(String productId) {
        try (var exucutor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<ProviderConfig> providers = config.providers();
            List<Future<ProviderResult>> futures = new ArrayList<>();
            for (ProviderConfig provider : providers) {
                futures.add(exucutor.submit(() -> fetchOne(provider, productId)));
            }
            List<ProviderResult> results = new ArrayList<>();
            for (int i = 0; i < providers.size(); i++) {
                results.add(awaitResult(providers.get(i).id(), futures.get(i)));
            }
            return results;
        }
    }

    private ProviderResult fetchOne(ProviderConfig provider, String productId) {
        try {
            String body = client.fetch(provider.url(), productId);
            ProviderAdapter adapter = ProviderAdapters.forProvider(provider.id(), mapper);
            return ProviderResult.ok(provider.id(), adapter.parse(provider.id(), productId, body));
        } catch (IOException e) {
            return ProviderResult.failed(provider.id(), errorText(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ProviderResult.failed(provider.id(), "Запрос был прерван");
        } catch (IllegalArgumentException | AdapterParseException e) {
            return ProviderResult.failed(provider.id(), errorText(e));
        }
    }

    private static ProviderResult awaitResult(String providerId, Future<ProviderResult> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ;
            return ProviderResult.failed(providerId, "Ожидание результат было прервано.");
        } catch (ExecutionException e) {
            return ProviderResult.failed(providerId, errorText((e.getCause())));
        }
    }

    private static String errorText(@Nullable Throwable error) {
        if (error == null) {
            return "Неизвестная ошибка";
        }
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
