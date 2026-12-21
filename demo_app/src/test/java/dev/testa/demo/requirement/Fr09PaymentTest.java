package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.testa.demo.order.InvalidStatusTransitionException;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-09")
class Fr09PaymentTest {
    @Test @Tag("DEMO-PAYMENT-001")
    @DisplayName("DEMO-PAYMENT-001: A pending order can be paid")
    void pendingOrderCanBePaid() {
        Order order = new Order();
        order.pay();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test @Tag("DEMO-PAYMENT-002")
    @DisplayName("DEMO-PAYMENT-002: A paid order cannot be paid a second time")
    void paidOrderCannotBePaidTwice() {
        Order order = new Order();
        order.pay();
        assertThatThrownBy(order::pay).isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }
}
