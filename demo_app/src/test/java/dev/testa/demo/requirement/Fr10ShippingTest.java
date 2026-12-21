package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.testa.demo.order.InvalidStatusTransitionException;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-10")
class Fr10ShippingTest {
    @Test @Tag("DEMO-SHIPPING-001")
    @DisplayName("DEMO-SHIPPING-001: A paid order can be shipped")
    void paidOrderCanBeShipped() {
        Order order = new Order();
        order.pay();
        order.ship();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test @Tag("DEMO-SHIPPING-002")
    @DisplayName("DEMO-SHIPPING-002: An unpaid order cannot be shipped")
    void unpaidOrderCannotBeShipped() {
        Order order = new Order();
        assertThatThrownBy(order::ship).isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    }
}
