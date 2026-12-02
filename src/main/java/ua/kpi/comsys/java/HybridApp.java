package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.java.ProductBatchQuery;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

import java.util.List;

public class HybridApp {

    public static void main(String[] args) {
        JavaProductRepository repository = new JavaProductRepository();

        // 1. Виклик Kotlin Extension-функції з Java як статичного методу
        System.out.println(RepositoryExtensionsKt.storeHeader(repository));

        // 2. Передача Java Record через межу ABI (IDs 999L і 888L відсутні в БД -> null -> defaultPrice = 10)
        ProductBatchQuery query = new ProductBatchQuery(
                List.of(101L, 102L, 999L, 104L, 888L),
                "HARDWARE"
        );

        // 3. Ініціалізація через @JvmStatic фабрику без .Companion та виклик @JvmOverloads методу
        try (ProductCatalogOptimizer optimizer = ProductCatalogOptimizer.withDefaultLoom(repository)) {
            long startNanos = System.nanoTime();
            PricingSummary summary = optimizer.calculateBatchValueAsync(query).join();
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

            System.out.println("Processed items count : " + summary.processedCount());
            System.out.println("Total catalog value   : " + summary.totalCatalogValue() + " UAH");
            System.out.println("Categories            : " + summary.categories());
            System.out.println("Parallel Loom time    : " + elapsedMs + " ms (5 blocking I/O calls)");
        }
    }
}
