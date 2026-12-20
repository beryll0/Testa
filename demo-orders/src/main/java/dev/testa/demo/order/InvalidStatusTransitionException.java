package dev.testa.demo.order;

import dev.testa.demo.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidStatusTransitionException extends ApiException {

    private final OrderStatus from;
    private final OrderStatus to;

    public InvalidStatusTransitionException(OrderStatus from, OrderStatus to) {
        super(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                "Cannot change order status from " + from + " to " + to + ".");
        this.from = from;
        this.to = to;
    }

    public OrderStatus getFrom() {
        return from;
    }

    public OrderStatus getTo() {
        return to;
    }
}
