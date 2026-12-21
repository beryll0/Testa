package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;

import dev.testa.demo.common.Money;
import dev.testa.demo.order.Order;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-08")
class Fr08OrderPricingTest {
    @Test @Tag("DEMO-PRICING-001")
    @DisplayName("DEMO-PRICING-001: Order total uses exact decimal arithmetic")
    void orderTotalUsesExactDecimalArithmetic() {
        Order order = new Order();
        order.addItem(1L, "Keyboard", Money.of("0.10"), 3);
        order.addItem(2L, "Mouse", Money.of("19.99"), 7);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("140.23");
        assertThat(order.getTotalAmount().scale()).isEqualTo(2);
    }

    @Test @Tag("DEMO-PRICING-002")
    @DisplayName("DEMO-PRICING-002: Orders of 5000.00 or more receive a 10 percent discount (intentional failure)")
    void qualifyingOrderReceivesTenPercentDiscount() {
        // Intentional failing acceptance test: discount support is not implemented in this demo.
        Order order = new Order();
        order.addItem(3L, "Monitor", Money.of("5000.00"), 1);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("4500.00");
    }
}
