package academy.dealradar.cli;

import academy.dealradar.adapter.ProviderAAdapter;
import academy.dealradar.adapter.ProviderAdapter;
import academy.dealradar.client.ProviderClient;
import academy.dealradar.config.AppConfig;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.util.List;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "cli deal-radar", mixinStandardHelpOptions = true)
public class CliCommand implements Runnable {
    @Option(
            names = {"-c", "--config"},
            required = true,
            description = "Путь к JSON файлу")
    private File configFile;

    @Option(
            names = {"-p", "--product"},
            description = "ID товара")
    private String productId;

    @Option(
            names = {"--all"},
            description = "Искать все товары")
    private boolean all;

    @Override
    public void run() {
        if (productId == null && !all) {
            System.err.println("Необходимо указать флаги --product или --all");
            System.exit(2);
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
                System.out.println("Ищится " + targetProducts + " в " + provider.id());
                try {
                    String response = client.fetch(provider.url(), targetProduct);
                    List<Offer> offers = adapter.parse(provider.id(), targetProduct, response);

                    if (offers.isEmpty()) {
                        System.out.println("В " + provider.id() + "ничего не найдено.");
                    } else {
                        Offer best = offers.get(0);
                        System.out.println("В " + provider.id() + "найдено.");
                        System.out.println("Лучшее предложение: " + best.title());
                        System.out.println("Цена: "
                                + formatMoney(
                                        best.price().amount(), best.price().currency()));
                    }
                } catch (Exception e) {
                    System.out.println(provider.id() + "не ответил ничего " + e.getMessage());
                }
            }
            System.exit(0);
        } catch (IllegalArgumentException e) {
            System.err.println("Произошла ошибка при валидации конфига - " + e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            System.err.println("Произошла ошибка при выполнение - " + e.getMessage());
            System.exit(1);
        }
    }

    private static String formatMoney(long amount, String currency) {
        long rubles = amount / 100;
        long kopecks = Math.abs(amount % 100);
        return rubles + "." + String.format("%02d", kopecks) + " " + currency;
    }
}
