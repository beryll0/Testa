package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.common.NotFoundException;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderRepository;
import dev.testa.demo.order.OrderService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-12")
class Fr12OrderLookupTest {
    @Test @Tag("DEMO-LOOKUP-001")
    @DisplayName("DEMO-LOOKUP-001: Existing order details include items, total and status")
    void existingOrderDetailsAreReturned() {
        Order order = new Order();
        order.addItem(1L, "Keyboard", Money.of("749.90"), 2);
        OrderRepository repository = mock(OrderRepository.class);
        when(repository.findById(12L)).thenReturn(Optional.of(order));
        var result = new OrderService(repository, mock(dev.testa.demo.product.ProductRepository.class)).get(12L);
        assertThat(result.items()).hasSize(1);
        assertThat(result.totalAmount()).isEqualByComparingTo("1499.80");
        assertThat(result.status()).isEqualTo(dev.testa.demo.order.OrderStatus.PENDING);
    }

    @Test @Tag("DEMO-LOOKUP-002")
    @DisplayName("DEMO-LOOKUP-002: Unknown order ID raises ORDER_NOT_FOUND")
    void unknownOrderRaisesNotFound() {
        OrderRepository repository = mock(OrderRepository.class);
        when(repository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> new OrderService(repository, mock(dev.testa.demo.product.ProductRepository.class)).get(999L))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("Order not found");
    }
}
