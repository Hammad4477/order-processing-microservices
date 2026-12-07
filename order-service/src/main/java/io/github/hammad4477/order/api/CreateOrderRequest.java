package io.github.hammad4477.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank @Email String customerEmail,
        @NotEmpty @Valid List<Item> items) {

    public record Item(
            @NotBlank String sku,
            @Min(1) int quantity,
            @NotNull @DecimalMin(value = "0.01") BigDecimal unitPrice) {
    }
}
