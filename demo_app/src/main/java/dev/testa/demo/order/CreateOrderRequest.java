package dev.testa.demo.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "at least one order item is required") List<@Valid @NotNull Item> items) {

    public record Item(
            @NotNull(message = "productId is required") Long productId,
            @NotNull(message = "quantity is required") @Positive(message = "quantity must be greater than zero") Integer quantity) {
    }
}
