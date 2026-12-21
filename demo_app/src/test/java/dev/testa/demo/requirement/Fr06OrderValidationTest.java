package dev.testa.demo.requirement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.testa.demo.common.ApiException;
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

@Tag("FR-06")
class Fr06OrderValidationTest {
    @Test @Tag("DEMO-ORDER-003")
    @DisplayName("DEMO-ORDER-003: Duplicate product IDs in one order are rejected")
    void duplicateProductIsRejected() {
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        var service = new OrderService(orders, products);
        assertThatThrownBy(() -> service.create(new CreateOrderRequest(List.of(
                new CreateOrderRequest.Item(1L, 1), new CreateOrderRequest.Item(1L, 2)))))
                .isInstanceOf(ApiException.class).hasMessageContaining("same product");
        verify(products, never()).findAllByIdForUpdate(anyCollection());
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any(Order.class));
    }

    @Test @Tag("DEMO-ORDER-004")
    @DisplayName("DEMO-ORDER-004: An order referencing an unknown product is rejected")
    void unknownProductInOrderIsRejected() {
        ProductRepository products = mock(ProductRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        when(products.findAllByIdForUpdate(anyCollection())).thenReturn(List.of());
        var service = new OrderService(orders, products);
        assertThatThrownBy(() -> service.create(new CreateOrderRequest(List.of(new CreateOrderRequest.Item(999L, 1)))))
                .isInstanceOf(ApiException.class).hasMessageContaining("not found");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any(Order.class));
    }
}
