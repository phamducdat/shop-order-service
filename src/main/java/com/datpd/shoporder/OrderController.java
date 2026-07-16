package com.datpd.shoporder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, Order> orders = new ConcurrentHashMap<>();

    @GetMapping
    public List<Order> listOrders() {
        return orders.values()
                .stream()
                .sorted(Comparator.comparing(Order::id))
                .toList();
    }

    @GetMapping("/{id}")
    public Order getOrder(@PathVariable long id) {
        return findOrder(id);
    }

    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody CreateOrderRequest request) {
        validate(request);

        List<OrderItem> items = request.items()
                .stream()
                .map(item -> {
                    BigDecimal lineAmount = item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
                    return new OrderItem(
                            clean(item.sku()),
                            clean(item.name()),
                            item.quantity(),
                            item.unitPrice(),
                            lineAmount
                    );
                })
                .toList();

        BigDecimal totalAmount = items.stream()
                .map(OrderItem::lineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order(
                idGenerator.getAndIncrement(),
                clean(request.customerName()),
                items,
                totalAmount,
                OrderStatus.CREATED,
                Instant.now()
        );
        orders.put(order.id(), order);

        return ResponseEntity.created(URI.create("/orders/" + order.id())).body(order);
    }

    @PatchMapping("/{id}/status")
    public Order updateOrderStatus(@PathVariable long id, @RequestBody UpdateOrderStatusRequest request) {
        if (request == null || request.status() == null) {
            throw badRequest("status is required");
        }

        Order updatedOrder = findOrder(id).withStatus(request.status());
        orders.put(id, updatedOrder);
        return updatedOrder;
    }

    private Order findOrder(long id) {
        Order order = orders.get(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id);
        }
        return order;
    }

    private static void validate(CreateOrderRequest request) {
        if (request == null) {
            throw badRequest("request body is required");
        }
        if (!hasText(request.customerName())) {
            throw badRequest("customerName is required");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw badRequest("items must not be empty");
        }

        for (CreateOrderItemRequest item : request.items()) {
            if (item == null) {
                throw badRequest("item must not be null");
            }
            if (!hasText(item.sku())) {
                throw badRequest("item sku is required");
            }
            if (!hasText(item.name())) {
                throw badRequest("item name is required");
            }
            if (item.quantity() <= 0) {
                throw badRequest("item quantity must be greater than 0");
            }
            if (item.unitPrice() == null || item.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw badRequest("item unitPrice must be greater than 0");
            }
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String clean(String value) {
        return value.trim();
    }

    public record CreateOrderRequest(String customerName, List<CreateOrderItemRequest> items) {
    }

    public record CreateOrderItemRequest(String sku, String name, int quantity, BigDecimal unitPrice) {
    }

    public record UpdateOrderStatusRequest(OrderStatus status) {
    }

    public record Order(
            long id,
            String customerName,
            List<OrderItem> items,
            BigDecimal totalAmount,
            OrderStatus status,
            Instant createdAt
    ) {
        public Order {
            items = List.copyOf(items);
        }

        public Order withStatus(OrderStatus status) {
            return new Order(id, customerName, items, totalAmount, status, createdAt);
        }
    }

    public record OrderItem(
            String sku,
            String name,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineAmount
    ) {
    }

    public enum OrderStatus {
        CREATED,
        PAID,
        SHIPPED,
        CANCELLED
    }
}
