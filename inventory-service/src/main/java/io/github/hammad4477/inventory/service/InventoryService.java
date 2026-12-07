package io.github.hammad4477.inventory.service;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.OrderLine;
import io.github.hammad4477.inventory.api.ProductNotFoundException;
import io.github.hammad4477.inventory.domain.ProcessedOrder;
import io.github.hammad4477.inventory.domain.ProcessedOrderRepository;
import io.github.hammad4477.inventory.domain.Product;
import io.github.hammad4477.inventory.domain.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository products;
    private final ProcessedOrderRepository processedOrders;

    public InventoryService(ProductRepository products, ProcessedOrderRepository processedOrders) {
        this.products = products;
        this.processedOrders = processedOrders;
    }

    /**
     * Reserves every line of the order, or nothing at all. If the order was
     * seen before, the stored answer is returned again without touching stock.
     */
    @Transactional
    public InventoryResultEvent reserve(OrderCreatedEvent order) {
        Optional<ProcessedOrder> previous = processedOrders.findById(order.orderId());
        if (previous.isPresent()) {
            log.info("Order {} already processed, replaying stored result", order.orderId());
            ProcessedOrder p = previous.get();
            return new InventoryResultEvent(p.getOrderId(), p.isReserved(), p.getReason());
        }

        Map<String, Integer> wanted = order.lines().stream()
                .collect(Collectors.toMap(OrderLine::sku, OrderLine::quantity, Integer::sum));
        Map<String, Product> stock = products.lockAllBySku(wanted.keySet()).stream()
                .collect(Collectors.toMap(Product::getSku, Function.identity()));

        String problem = findProblem(wanted, stock);
        InventoryResultEvent result;
        if (problem == null) {
            wanted.forEach((sku, qty) -> stock.get(sku).reserve(qty));
            result = InventoryResultEvent.reserved(order.orderId());
            log.info("Reserved stock for order {}", order.orderId());
        } else {
            result = InventoryResultEvent.rejected(order.orderId(), problem);
            log.info("Rejected order {}: {}", order.orderId(), problem);
        }
        processedOrders.save(new ProcessedOrder(order.orderId(), result.reserved(), result.reason()));
        return result;
    }

    private String findProblem(Map<String, Integer> wanted, Map<String, Product> stock) {
        for (Map.Entry<String, Integer> line : wanted.entrySet()) {
            Product product = stock.get(line.getKey());
            if (product == null) {
                return "Unknown product " + line.getKey();
            }
            if (!product.hasAtLeast(line.getValue())) {
                return "Not enough stock for " + line.getKey() + " (available "
                        + product.getAvailableQuantity() + ", requested " + line.getValue() + ")";
            }
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return products.findAll();
    }

    @Transactional(readOnly = true)
    public Product find(String sku) {
        return products.findById(sku).orElseThrow(() -> new ProductNotFoundException(sku));
    }

    @Transactional
    public Product restock(String sku, int quantity) {
        Product product = products.findById(sku).orElseThrow(() -> new ProductNotFoundException(sku));
        product.restock(quantity);
        return product;
    }
}
