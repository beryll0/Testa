package dev.testa.demo.order;

import dev.testa.demo.common.ApiException;
import dev.testa.demo.common.NotFoundException;
import dev.testa.demo.product.Product;
import dev.testa.demo.product.ProductRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order business rules. Every operation runs in a single transaction; when a rule is violated
 * no stock or order change is persisted.
 */
@Service
@Transactional
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, ProductRepository products) {
        this.orders = orders;
        this.products = products;
    }

    public OrderResponse create(CreateOrderRequest request) {
        List<CreateOrderRequest.Item> items = request.items();
        rejectDuplicateProducts(items);

        Set<Long> ids = items.stream().map(CreateOrderRequest.Item::productId).collect(Collectors.toSet());
        Map<Long, Product> byId = products.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        // 1) Validate every item before changing anything (no partial updates).
        List<String> missing = new ArrayList<>();
        List<String> insufficient = new ArrayList<>();
        for (CreateOrderRequest.Item item : items) {
            Product product = byId.get(item.productId());
            if (product == null) {
                missing.add("productId " + item.productId());
            } else if (!product.hasStock(item.quantity())) {
                insufficient.add("productId " + product.getId() + ": requested " + item.quantity()
                        + ", available " + product.getStock());
            }
        }
        if (!missing.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product in order not found.", missing);
        }
        if (!insufficient.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Insufficient stock.", insufficient);
        }

        // 2) Decrease stock and create the order.
        Order order = new Order();
        for (CreateOrderRequest.Item item : items) {
            Product product = byId.get(item.productId());
            product.decreaseStock(item.quantity());
            order.addItem(product.getId(), product.getName(), product.getPrice(), item.quantity());
        }
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(find(id));
    }

    public OrderResponse pay(Long id) {
        Order order = find(id);
        order.pay();
        return OrderResponse.from(order);
    }

    public OrderResponse ship(Long id) {
        Order order = find(id);
        order.ship();
        return OrderResponse.from(order);
    }

    public OrderResponse cancel(Long id) {
        Order order = find(id);
        order.cancel();
        Set<Long> ids = order.getItems().stream().map(OrderItem::getProductId).collect(Collectors.toSet());
        Map<Long, Product> byId = products.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (OrderItem item : order.getItems()) {
            Product product = byId.get(item.getProductId());
            if (product != null) {
                product.increaseStock(item.getQuantity());
            }
        }
        return OrderResponse.from(order);
    }

    private Order find(Long id) {
        return orders.findById(id)
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", "Order not found: " + id));
    }

    private static void rejectDuplicateProducts(List<CreateOrderRequest.Item> items) {
        Set<Long> seen = new HashSet<>();
        List<String> duplicates = items.stream()
                .map(CreateOrderRequest.Item::productId)
                .filter(id -> !seen.add(id))
                .distinct()
                .map(id -> "productId " + id)
                .toList();
        if (!duplicates.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_PRODUCT",
                    "The same product cannot appear more than once in an order.", duplicates);
        }
    }
}
