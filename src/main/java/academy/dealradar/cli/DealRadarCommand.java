package academy.dealradar.cli;

import academy.dealradar.adapter.ProviderAAdapter;
import academy.dealradar.adapter.ProviderAdapter;
import academy.dealradar.client.ProviderClient;
import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.util.List;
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

            var provider = config.providers().get(0);
            ProviderAdapter adapter = new ProviderAAdapter(mapper);
            ProviderClient client = new ProviderClient(config.timeout());

            List<String> targetProducts = productId != null
                    ? List.of(productId)
                    : config.products().stream().map(p -> p.id()).toList();

            for (String targetProduct : targetProducts) {
                processProduct(client, adapter, provider, targetProduct);
            }
            System.exit(EXIT_SUCCESS);
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка при валидации конфига - " + e.getMessage());
            System.exit(EXIT_INVALID_ARGS);
        } catch (IOException e) {
            System.err.println("Во время чтения конфига произошла ошибка -  " + e.getMessage());
            System.exit(EXIT_ERROR);
        }
    }

    private void processProduct(
            ProviderClient client, ProviderAdapter adapter, ProviderConfig provider, String targetProduct) {
        System.out.println("Ищется" + targetProduct + " в " + provider.id());
        try {
            String response = client.fetch(provider.url(), targetProduct);
            List<Offer> offers = adapter.parse(provider.id(), targetProduct, response);
            printOffers(provider.id(), offers);
        } catch (IOException | InterruptedException | IllegalArgumentException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            System.out.println(provider.id() + " не ответил (" + e.getMessage() + ")");
        }
    }

    private void printOffers(String providerId, List<Offer> offers) {
        if (offers.isEmpty()) {
            System.out.println(providerId + " -> не найдено предложений");
            return;
        }
        Offer best = offers.get(0);
        System.out.println(providerId + " -> OK");
        System.out.println("Лучшее предложение - " + best.title());
        System.out.println(
                "Цена - " + formatMoney(best.price().amount(), best.price().currency()));
    }

    private static String formatMoney(long amountMinor, String currency) {
        long rubles = amountMinor / KOPECKS_IN_RUBLE;
        long kopecks = Math.abs(amountMinor % KOPECKS_IN_RUBLE);
        return rubles + "." + String.format("%02d", kopecks) + " " + currency;
    }
}
