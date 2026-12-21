package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.model.OfferSelector;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: выбор лучшего предложения. */
@DisplayName("MR2. Выбор лучшего предложения")
class OfferSelectionTest {
    private static Offer offer(String providerId, long amount, int deliveryDays, boolean available) {
        return new Offer(
                "headphones-x",
                providerId,
                "Товар (" + providerId + ")",
                new Money(amount, "RUB"),
                "https://example/" + providerId,
                available,
                deliveryDays);
    }

    @Test
    @DisplayName("Выбирается минимальная цена")
    void cheapestOfferWins() {
        List<Offer> offers = List.of(
                offer("provider-a", 300000, 1, true),
                offer("provider-b", 100000, 5, true),
                offer("provider-c", 200000, 2, true));

        Optional<Offer> best = OfferSelector.best(offers, "RUB");

        assertThat(best).isPresent();
        assertThat(best.orElseThrow().providerId()).isEqualTo("provider-b");
        assertThat(best.orElseThrow().price().amount()).isEqualTo(100000L);
    }

    @Test
    @DisplayName("При равной цене выигрывает меньший срок доставки")
    void deliveryBreaksPriceTie() {
        List<Offer> offers = List.of(offer("provider-b", 739000, 5, true), offer("provider-c", 739000, 3, true));

        Optional<Offer> best = OfferSelector.best(offers, "RUB");

        assertThat(best.orElseThrow().providerId()).isEqualTo("provider-c");
    }

    @Test
    @DisplayName("При полном равенстве выигрывает лексикографически меньший providerId")
    void providerIdBreaksFullTie() {
        List<Offer> offers = List.of(offer("provider-b", 3490000, 3, true), offer("provider-a", 3490000, 3, true));

        Optional<Offer> best = OfferSelector.best(offers, "RUB");

        assertThat(best.orElseThrow().providerId()).isEqualTo("provider-a");
    }

    @Test
    @DisplayName("Недоступные офферы не участвуют в выборе")
    void unavailableOffersAreIgnored() {
        List<Offer> offers = List.of(offer("provider-c", 100000, 1, false), offer("provider-b", 200000, 5, true));

        Optional<Offer> best = OfferSelector.best(offers, "RUB");

        assertThat(best.orElseThrow().providerId()).isEqualTo("provider-b");
        assertThat(OfferSelector.best(List.of(offer("provider-a", 100000, 1, false)), "RUB"))
                .isEmpty();
    }
}
