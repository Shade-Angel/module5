package academy.dealradar.client;

import java.io.IOException;

public final class RetryClient {
    private static final int HTTP_TO_MANY_REQUEST = 429;
    private static final int HTTP_SERVER_ERROR = 500;
    private final ProviderClient delegate;
    private final int retryCount;

    public RetryClient(ProviderClient delegate, int retryCount) {
        this.delegate = delegate;
        this.retryCount = retryCount;
    }

    public String fetch(String url, String productId) throws IOException, InterruptedException {
        for (int attempt = 0; ; attempt++) {
            try {
                return delegate.fetch(url, productId);
            } catch (ProviderHttpException e) {
                if (attempt >= retryCount || !isRetryable(e.statusCode())) {
                    throw e;
                }
            }
        }
    }

    private static boolean isRetryable(int statusCode) {
        return statusCode == HTTP_TO_MANY_REQUEST || statusCode >= HTTP_SERVER_ERROR;
    }
}
