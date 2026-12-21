package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.order.InvalidStatusTransitionException;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderRepository;
import dev.testa.demo.order.OrderService;
import dev.testa.demo.order.OrderStatus;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-11")
class Fr11CancellationTest {
    @Test @Tag("DEMO-CANCEL-001")
    @DisplayName("DEMO-CANCEL-001: Cancelling a pending order restores its stock")
    void cancellationRestoresStock() {
        Product mouse = new Product(2L, "Mouse", Money.of("249.50"), 6);
        Order order = new Order();
        order.addItem(2L, "Mouse", Money.of("249.50"), 2);
        OrderRepository orders = mock(OrderRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        when(orders.findById(7L)).thenReturn(Optional.of(order));
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));
        new OrderService(orders, products).cancel(7L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(mouse.getStock()).isEqualTo(8);
    }

    @Test @Tag("DEMO-CANCEL-002")
    @DisplayName("DEMO-CANCEL-002: A shipped order cannot be cancelled")
    void shippedOrderCannotBeCancelled() {
        Order order = new Order();
        order.addItem(2L, "Mouse", Money.of("249.50"), 2);
        order.pay();
        order.ship();
        assertThatThrownBy(order::cancel).isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }
}
