package io.github.hammad4477.inventory.service;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.OrderLine;
import io.github.hammad4477.inventory.domain.ProcessedOrder;
import io.github.hammad4477.inventory.domain.ProcessedOrderRepository;
import io.github.hammad4477.inventory.domain.Product;
import io.github.hammad4477.inventory.domain.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    ProductRepository products;

    @Mock
    ProcessedOrderRepository processedOrders;

    @InjectMocks
    InventoryService service;

    private static OrderCreatedEvent order(long id, OrderLine... lines) {
        return new OrderCreatedEvent(id, "ali@example.com", List.of(lines), BigDecimal.TEN, Instant.now());
    }

    @Test
    void reservesAllLinesWhenStockIsAvailable() {
        Product keyboard = new Product("KB-101", "Keyboard", 5);
        Product mouse = new Product("MS-202", "Mouse", 5);
        when(products.lockAllBySku(anyCollection())).thenReturn(List.of(keyboard, mouse));

        InventoryResultEvent result = service.reserve(order(1, new OrderLine("KB-101", 2), new OrderLine("MS-202", 5)));

        assertThat(result.reserved()).isTrue();
        assertThat(keyboard.getAvailableQuantity()).isEqualTo(3);
        assertThat(mouse.getAvailableQuantity()).isZero();
        verify(processedOrders).save(any(ProcessedOrder.class));
    }

    @Test
    void rejectsWholeOrderWhenOneLineIsShort() {
        Product keyboard = new Product("KB-101", "Keyboard", 5);
        Product monitor = new Product("MN-303", "Monitor", 1);
        when(products.lockAllBySku(anyCollection())).thenReturn(List.of(keyboard, monitor));

        InventoryResultEvent result = service.reserve(order(2, new OrderLine("KB-101", 2), new OrderLine("MN-303", 3)));

        assertThat(result.reserved()).isFalse();
        assertThat(result.reason()).contains("MN-303");
        assertThat(keyboard.getAvailableQuantity()).as("nothing reserved").isEqualTo(5);
    }

    @Test
    void rejectsUnknownProduct() {
        when(products.lockAllBySku(anyCollection())).thenReturn(List.of());

        InventoryResultEvent result = service.reserve(order(3, new OrderLine("XX-999", 1)));

        assertThat(result.reserved()).isFalse();
        assertThat(result.reason()).isEqualTo("Unknown product XX-999");
    }

    @Test
    void duplicateOrderReplaysStoredResultWithoutTouchingStock() {
        when(processedOrders.findById(4L)).thenReturn(Optional.of(new ProcessedOrder(4L, true, null)));

        InventoryResultEvent result = service.reserve(order(4, new OrderLine("KB-101", 1)));

        assertThat(result.reserved()).isTrue();
        verify(products, never()).lockAllBySku(anyCollection());
        verify(processedOrders, never()).save(any());
    }

    @Test
    void sameSkuOnTwoLinesIsSummed() {
        Product keyboard = new Product("KB-101", "Keyboard", 3);
        when(products.lockAllBySku(anyCollection())).thenReturn(List.of(keyboard));

        InventoryResultEvent result = service.reserve(order(5, new OrderLine("KB-101", 2), new OrderLine("KB-101", 2)));

        assertThat(result.reserved()).isFalse();
        assertThat(keyboard.getAvailableQuantity()).isEqualTo(3);
    }
}
