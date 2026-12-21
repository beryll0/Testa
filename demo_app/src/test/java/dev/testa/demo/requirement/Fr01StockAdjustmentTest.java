package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.testa.demo.common.Money;
import dev.testa.demo.product.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-01")
class Fr01StockAdjustmentTest {
    @Test @Tag("DEMO-STOCK-001")
    @DisplayName("DEMO-STOCK-001: Stock increases and decreases by the requested quantity")
    void stockCanBeIncreasedAndDecreased() {
        Product product = new Product(1L, "Keyboard", Money.of("749.90"), 10);
        product.decreaseStock(3);
        assertThat(product.getStock()).isEqualTo(7);
        product.increaseStock(2);
        assertThat(product.getStock()).isEqualTo(9);
    }

    @Test @Tag("DEMO-STOCK-002")
    @DisplayName("DEMO-STOCK-002: Zero and negative stock adjustments are rejected")
    void nonPositiveAdjustmentsAreRejected() {
        Product product = new Product(1L, "Keyboard", Money.of("749.90"), 10);
        assertThatThrownBy(() -> product.decreaseStock(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> product.increaseStock(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(product.getStock()).isEqualTo(10);
    }
}
