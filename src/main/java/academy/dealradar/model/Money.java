package academy.dealradar.model;

import org.jspecify.annotations.NonNull;

public record Money(long amount, @NonNull String currency) {
    public Money {
        if (amount < 0) {
            throw new IllegalArgumentException("Цена не может быть отрицательной " + amount);
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Валюта не может быть null");
        }
    }
}
