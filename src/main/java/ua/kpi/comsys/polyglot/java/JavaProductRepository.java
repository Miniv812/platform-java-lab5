package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class JavaProductRepository {

    private static final Map<Long, BigDecimal> PRODUCT_PRICES = Map.of(
            101L, new BigDecimal("199.99"),
            102L, new BigDecimal("450.00"),
            103L, new BigDecimal("89.50"),
            104L, new BigDecimal("1299.00"),
            105L, new BigDecimal("320.25")
    );

    public @Nullable BigDecimal findBasePrice(long productId) {
        try {
            int delayMs = ThreadLocalRandom.current().nextInt(150, 251);
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Database query interrupted for productId=" + productId, e);
        }

        return PRODUCT_PRICES.get(productId);
    }

    public String getStoreLocation() {
        return "KPI-COMSYS-MAIN";
    }
}
