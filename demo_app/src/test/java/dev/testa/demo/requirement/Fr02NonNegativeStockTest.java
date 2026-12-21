package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.testa.demo.common.Money;
import dev.testa.demo.product.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-02")
class Fr02NonNegativeStockTest {
    @Test @Tag("DEMO-STOCK-003")
    @DisplayName("DEMO-STOCK-003: Decreasing more than available stock is rejected without changing stock")
    void cannotDecreaseBelowAvailableStock() {
        Product product = new Product(1L, "Keyboard", Money.of("749.90"), 2);
        assertThatThrownBy(() -> product.decreaseStock(3)).isInstanceOf(IllegalStateException.class);
        assertThat(product.getStock()).isEqualTo(2);
    }

    @Test @Tag("DEMO-STOCK-004")
    @DisplayName("DEMO-STOCK-004: A product cannot be created with negative stock")
    void negativeInitialStockIsRejected() {
        assertThatThrownBy(() -> new Product(1L, "Keyboard", Money.of("749.90"), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
