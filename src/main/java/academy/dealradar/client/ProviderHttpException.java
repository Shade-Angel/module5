package academy.dealradar.client;

import java.io.IOException;

public final class ProviderHttpException extends IOException {
    private final int statusCode;

    public ProviderHttpException(int statusCode) {
        super("HTTP ошибка " + statusCode);
        this.statusCode = statusCode;
    }

    public int statusCode() {
        return statusCode;
    }
}
