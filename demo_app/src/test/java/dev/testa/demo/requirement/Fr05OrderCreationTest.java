package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.Money;
import dev.testa.demo.order.CreateOrderRequest;
import dev.testa.demo.order.Order;
import dev.testa.demo.order.OrderRepository;
import dev.testa.demo.order.OrderService;
import dev.testa.demo.order.OrderStatus;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("FR-05")
class Fr05OrderCreationTest {
    @Test @Tag("DEMO-ORDER-001")
    @DisplayName("DEMO-ORDER-001: Valid order is created in PENDING status")
    void validOrderStartsPending() {
        Product keyboard = new Product(1L, "Keyboard", Money.of("749.90"), 10);
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(keyboard));
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        var response = new OrderService(orders, products).create(new CreateOrderRequest(List.of(new CreateOrderRequest.Item(1L, 2))));
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.items()).hasSize(1);
    }

    @Test @Tag("DEMO-ORDER-002")
    @DisplayName("DEMO-ORDER-002: Creating an order decreases stock by the ordered quantity")
    void creatingOrderDecreasesStock() {
        Product keyboard = new Product(1L, "Keyboard", Money.of("749.90"), 10);
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(keyboard));
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        new OrderService(orders, products).create(new CreateOrderRequest(List.of(new CreateOrderRequest.Item(1L, 4))));
        assertThat(keyboard.getStock()).isEqualTo(6);
    }
}
