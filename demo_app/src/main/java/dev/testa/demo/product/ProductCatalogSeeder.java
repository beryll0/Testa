package dev.testa.demo.product;

import dev.testa.demo.common.Money;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fixed initial catalog. Produces the same data at startup and in tests,
 * so test results never depend on execution order.
 */
@Component
public class ProductCatalogSeeder {

    public static final long KEYBOARD_ID = 1L;
    public static final long MOUSE_ID = 2L;
    public static final long MONITOR_ID = 3L;

    private final ProductRepository products;

    public ProductCatalogSeeder(ProductRepository products) {
        this.products = products;
    }

    public static List<Product> defaultProducts() {
        return List.of(
                new Product(KEYBOARD_ID, "Mechanical Keyboard", Money.of("749.90"), 10),
                new Product(MOUSE_ID, "Wireless Mouse", Money.of("249.50"), 25),
                new Product(MONITOR_ID, "27\" Monitor", Money.of("4999.00"), 5));
    }

    /** Clears the product table and reloads the default products. */
    @Transactional
    public void resetToDefaults() {
        products.deleteAllInBatch();
        products.saveAll(defaultProducts());
    }

    @Transactional
    public void seedIfEmpty() {
        if (products.count() == 0) {
            products.saveAll(defaultProducts());
        }
    }
}
