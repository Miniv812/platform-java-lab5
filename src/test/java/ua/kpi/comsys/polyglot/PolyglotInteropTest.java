package ua.kpi.comsys.polyglot;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.JavaProductRepository;
import ua.kpi.comsys.polyglot.java.PricingSummary;
import ua.kpi.comsys.polyglot.java.ProductBatchQuery;
import ua.kpi.comsys.polyglot.kotlin.ProductCatalogOptimizer;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolyglotInteropTest {

    private JavaProductRepository repository;
    private ProductCatalogOptimizer optimizer;

    @BeforeEach
    void setUp() {
        repository = new JavaProductRepository();
        optimizer = ProductCatalogOptimizer.withDefaultLoom(repository);
    }

    @AfterEach
    void tearDown() {
        optimizer.close();
    }

    @Test
    void storeHeader_shouldInvokeKotlinExtensionFunctionStaticallyFromJava() {
        String header = RepositoryExtensionsKt.storeHeader(repository);

        assertEquals("=== Store Catalog [KPI-COMSYS-MAIN] ===", header);
    }

    @Test
    void calculateBatchValueAsync_shouldUseDefaultPriceWhenRepositoryReturnsNull() {
        // 101 -> 199.99, 103 -> 89.50, 999 -> null (falls back to @JvmOverloads default = 10)
        ProductBatchQuery query = new ProductBatchQuery(List.of(101L, 103L, 999L), "ELECTRONICS");

        PricingSummary summary = optimizer.calculateBatchValueAsync(query).join();

        assertEquals(3, summary.processedCount());
        assertEquals(new BigDecimal("299.49"), summary.totalCatalogValue());
        assertEquals(List.of("ELECTRONICS"), summary.categories());
    }

    @Test
    void calculateBatchValueAsync_shouldApplyCustomDefaultPriceOverload() {
        // 102 -> 450.00, 777 -> null (falls back to custom 25.50)
        ProductBatchQuery query = new ProductBatchQuery(List.of(102L, 777L), "AUDIO");

        PricingSummary summary = optimizer.calculateBatchValueAsync(query, new BigDecimal("25.50")).join();

        assertEquals(2, summary.processedCount());
        assertEquals(new BigDecimal("475.50"), summary.totalCatalogValue());
        assertEquals(List.of("AUDIO"), summary.categories());
    }

    @Test
    void calculateBatchValueAsync_shouldExecuteConcurrentlyOnLoomVirtualThreads() {
        // 5 items x (150..250 ms) sequentially would take >= 750 ms; parallel Loom must finish under 450 ms
        ProductBatchQuery query = new ProductBatchQuery(List.of(101L, 102L, 103L, 104L, 105L), "ALL");

        long startNanos = System.nanoTime();
        PricingSummary summary = optimizer.calculateBatchValueAsync(query).join();
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        assertEquals(5, summary.processedCount());
        assertEquals(new BigDecimal("2358.74"), summary.totalCatalogValue());
        assertTrue(elapsedMs < 450, "Expected parallel Loom execution under 450 ms, but took " + elapsedMs + " ms");
    }

    @Test
    void productBatchQuery_shouldValidateNonNullFieldsInCompactConstructor() {
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(null, "HARDWARE"));
        assertThrows(NullPointerException.class, () -> new ProductBatchQuery(List.of(101L), null));
    }

    @Test
    void calculateBatchValueAsync_shouldThrowIllegalArgumentExceptionForInvalidInputs() {
        ProductBatchQuery emptyQuery = new ProductBatchQuery(List.of(), "EMPTY");
        ProductBatchQuery validQuery = new ProductBatchQuery(List.of(101L), "HARDWARE");
        BigDecimal negativePrice = new BigDecimal("-1.00");

        assertThrows(IllegalArgumentException.class, () -> optimizer.calculateBatchValueAsync(emptyQuery));
        assertThrows(IllegalArgumentException.class, () -> optimizer.calculateBatchValueAsync(validQuery, negativePrice));
    }
}
