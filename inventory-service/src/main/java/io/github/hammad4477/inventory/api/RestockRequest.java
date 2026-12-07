package io.github.hammad4477.inventory.api;

import jakarta.validation.constraints.Min;

public record RestockRequest(@Min(1) int quantity) {
}
