package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaProductRepository
import ua.kpi.comsys.polyglot.java.PricingSummary
import ua.kpi.comsys.polyglot.java.ProductBatchQuery
import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

class ProductCatalogOptimizer(
    private val repository: JavaProductRepository
) : AutoCloseable {

    private val loomExecutor = Executors.newVirtualThreadPerTaskExecutor()
    private val loomDispatcher = loomExecutor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + loomDispatcher)

    @Throws(IllegalArgumentException::class)
    suspend fun calculateBatchValue(
        query: ProductBatchQuery,
        defaultPrice: BigDecimal = BigDecimal.TEN
    ): PricingSummary {
        validateInputs(query, defaultPrice)

        val resolvedPrices = coroutineScope {
            query.productIds.map { productId ->
                async(loomDispatcher) {
                    // JSpecify @Nullable BigDecimal requires explicit null handling in Kotlin
                    repository.findBasePrice(productId) ?: defaultPrice
                }
            }.awaitAll()
        }

        val totalValue = resolvedPrices.fold(BigDecimal.ZERO, BigDecimal::add)
        val categories = listOf(query.categoryFilter)
        return PricingSummary(resolvedPrices.size, totalValue, categories)
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun calculateBatchValueAsync(
        query: ProductBatchQuery,
        defaultPrice: BigDecimal = BigDecimal.TEN
    ): CompletableFuture<PricingSummary> {
        validateInputs(query, defaultPrice)
        return scope.future {
            calculateBatchValue(query, defaultPrice)
        }
    }

    private fun validateInputs(query: ProductBatchQuery, defaultPrice: BigDecimal) {
        if (query.productIds.isEmpty()) {
            throw IllegalArgumentException("Product IDs list must not be empty")
        }
        if (defaultPrice < BigDecimal.ZERO) {
            throw IllegalArgumentException("Default price must not be negative")
        }
    }

    override fun close() {
        scope.cancel()
        loomDispatcher.close()
        loomExecutor.close()
    }

    companion object {
        @JvmStatic
        fun withDefaultLoom(repository: JavaProductRepository): ProductCatalogOptimizer {
            return ProductCatalogOptimizer(repository)
        }
    }
}
