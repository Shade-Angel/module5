package academy.dealradar.model;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class OfferSelector {
    private static final Comparator<Offer> BEST = Comparator.comparingLong(
                    (Offer offer) -> offer.price().amount())
            .thenComparingInt(Offer::deliveryDays)
            .thenComparing(Offer::providerId);

    private OfferSelector() {}

    public static Optional<Offer> best(List<Offer> offers, String currency) {
        return offers.stream()
                .filter(Offer::available)
                .filter(offer -> currency.equals(offer.price().currency()))
                .min(BEST);
    }
}
