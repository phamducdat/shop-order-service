package com.datpd.shoporder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

class OrderControllerTest {

    private final OrderController controller = new OrderController();

    @Test
    void createsAndReadsOrder() {
        OrderController.Order createdOrder = createOrder().getBody();

        OrderController.Order order = controller.getOrder(createdOrder.id());

        assertThat(order.customerName()).isEqualTo("Dat");
        assertThat(order.status()).isEqualTo(OrderController.OrderStatus.CREATED);
        assertThat(order.items()).hasSize(1);
        assertThat(order.items().getFirst().sku()).isEqualTo("SKU-001");
        assertThat(order.totalAmount()).isEqualByComparingTo("300000");
    }

    @Test
    void updatesOrderStatus() {
        OrderController.Order createdOrder = createOrder().getBody();

        OrderController.Order updatedOrder = controller.updateOrderStatus(
                createdOrder.id(),
                new OrderController.UpdateOrderStatusRequest(OrderController.OrderStatus.PAID)
        );

        assertThat(updatedOrder.status()).isEqualTo(OrderController.OrderStatus.PAID);
    }

    @Test
    void rejectsEmptyItems() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createOrder(new OrderController.CreateOrderRequest("Dat", List.of()))
        );

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<OrderController.Order> createOrder() {
        ResponseEntity<OrderController.Order> response = controller.createOrder(new OrderController.CreateOrderRequest(
                "Dat",
                List.of(new OrderController.CreateOrderItemRequest(
                        "SKU-001",
                        "Keyboard",
                        2,
                        new BigDecimal("150000")
                ))
        ));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).hasToString("/orders/" + response.getBody().id());
        return response;
    }
}
