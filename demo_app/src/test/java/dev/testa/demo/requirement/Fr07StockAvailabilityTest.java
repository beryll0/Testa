package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.order.CreateOrderRequest;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderRepository;
import dev.testa.demo.order.OrderService;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-07")
class Fr07StockAvailabilityTest {
    @Test @Tag("DEMO-ORDER-005")
    @DisplayName("DEMO-ORDER-005: Insufficient stock rejects the complete order without partial changes")
    void insufficientStockDoesNotPartiallyChangeProducts() {
        Product keyboard = new Product(1L, "Keyboard", Money.of("749.90"), 10);
        Product monitor = new Product(3L, "Monitor", Money.of("4999.00"), 2);
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(keyboard, monitor));
        var service = new OrderService(orders, products);
        assertThatThrownBy(() -> service.create(new CreateOrderRequest(List.of(
                new CreateOrderRequest.Item(1L, 1), new CreateOrderRequest.Item(3L, 3)))))
                .hasMessageContaining("Insufficient stock");
        assertThat(keyboard.getStock()).isEqualTo(10);
        assertThat(monitor.getStock()).isEqualTo(2);
        verify(orders, never()).save(any(Order.class));
    }

    @Test @Tag("DEMO-ORDER-006")
    @DisplayName("DEMO-ORDER-006: Ordering exactly the remaining stock succeeds")
    void exactAvailableStockCanBeOrdered() {
        Product mouse = new Product(2L, "Mouse", Money.of("249.50"), 3);
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        new OrderService(orders, products).create(new CreateOrderRequest(List.of(new CreateOrderRequest.Item(2L, 3))));
        assertThat(mouse.getStock()).isZero();
    }
}
