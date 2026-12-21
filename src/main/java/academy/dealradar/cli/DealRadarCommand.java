package academy.dealradar.cli;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.Offer;
import academy.dealradar.model.OfferSelector;
import academy.dealradar.model.ProviderError;
import academy.dealradar.service.DealRadarService;
import academy.dealradar.service.SearchResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "deal-radar", mixinStandardHelpOptions = true, version = "deal-radar 1.0")
public class DealRadarCommand implements Runnable {

    private static final int EXIT_SUCCESS = 0;
    private static final int EXIT_ERROR = 1;
    private static final int EXIT_INVALID_ARGS = 2;
    private static final int KOPECKS_IN_RUBLE = 100;

    @Option(
            names = {"-c", "--config"},
            description = "Путь к JSON файлуу")
    private @Nullable File configFile;

    @Option(
            names = {"-p", "--product"},
            description = "ID товара для поиска")
    private @Nullable String productId;

    @Option(
            names = {"--all"},
            description = "Все товары из конфига")
    private boolean all;

    @Override
    public void run() {
        if (configFile == null && productId == null && !all) {
            System.out.println("Используйте --help для справки.");
            System.exit(EXIT_SUCCESS);
            return;
        }

        if (configFile == null || (productId == null && !all)) {
            System.err.println("Надо указать --config, а также --product или --all");
            System.exit(EXIT_INVALID_ARGS);
            return;
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            AppConfig config = mapper.readValue(configFile, AppConfig.class);
            System.exit(searchAll(config, mapper));
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка при валидации конфига - " + e.getMessage());
            System.exit(EXIT_INVALID_ARGS);
        } catch (IOException e) {
            System.err.println("Во время чтения конфига произошла ошибка -  " + e.getMessage());
            System.exit(EXIT_ERROR);
        }
    }

    private int searchAll(AppConfig config, ObjectMapper mapper) {
        DealRadarService service = new DealRadarService(config, mapper);
        List<String> targets = productId != null
                ? List.of(productId)
                : config.products().stream().map(ProductConfig::id).toList();
        boolean anyAlive = false;
        for (String target : targets) {
            SearchResult result = service.search(target);
            printProductResult(config, result);
            anyAlive |= result.providerErr().size() < config.providers().size();
        }
        return anyAlive ? EXIT_SUCCESS : EXIT_ERROR;
    }

    private static void printProductResult(AppConfig config, SearchResult result) {
        System.out.println("Товар: " + result.productId());
        for (ProviderConfig provider : config.providers()) {
            printProviderStatus(provider.id(), result);
        }
        Optional<Offer> best = OfferSelector.best(result.offers(), config.currency());
        if (best.isPresent()) {
            Offer offer = best.get();
            System.out.println("Лучшее предложение " + offer.providerId() + " - " + offer.title());
            System.out.println(
                    "Цена: " + formatMoney(offer.price().amount(), offer.price().currency()));
        } else {
            System.out.println("Подходящих предложений нет");
        }
    }

    private static void printProviderStatus(String providerId, SearchResult result) {
        Optional<ProviderError> error = result.providerErr().stream()
                .filter(e -> e.providerId().equals(providerId))
                .findFirst();
        if (error.isPresent()) {
            System.out.println("Ошибка " + error.get().message() + " в " + providerId);
        } else {
            System.out.println("Всё прошло хорошо");
        }
    }

    private static String formatMoney(long amountMinor, String currency) {
        long rubles = amountMinor / KOPECKS_IN_RUBLE;
        long kopecks = Math.abs(amountMinor % KOPECKS_IN_RUBLE);
        return rubles + "." + String.format("%02d", kopecks) + " " + currency;
    }
}
