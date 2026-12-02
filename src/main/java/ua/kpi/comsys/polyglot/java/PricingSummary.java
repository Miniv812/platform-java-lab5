package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.List;

public record PricingSummary(
        int processedCount,
        BigDecimal totalCatalogValue,
        List<String> categories
) {
}
