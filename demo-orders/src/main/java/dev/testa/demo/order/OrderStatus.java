package dev.testa.demo.order;

import java.util.EnumSet;
import java.util.Set;

/**
 * Order statuses and allowed transitions.
 *
 * <pre>
 * PENDING ──pay──► PAID ──ship──► SHIPPED
 *    │               │
 *    └──cancel──┬────┘
 *               ▼
 *           CANCELLED
 * </pre>
 */
public enum OrderStatus {
    PENDING,
    PAID,
    SHIPPED,
    CANCELLED;

    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(SHIPPED, CANCELLED);
            case SHIPPED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return allowedNext().contains(target);
    }
}
