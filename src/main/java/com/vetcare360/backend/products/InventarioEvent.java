package com.vetcare360.products;

import java.util.UUID;

public record InventarioEvent(
        String eventId,
        String accion,
        Long productoId,
        String nombre,
        Double precio,
        Integer stock
) {
    public InventarioEvent(
            String accion,
            Long productoId,
            String nombre,
            Double precio,
            Integer stock
    ) {
        this(
                UUID.randomUUID().toString(),
                accion,
                productoId,
                nombre,
                precio,
                stock
        );
    }
}