
package com.vetcare360.backend;

import com.vetcare360.backend.compras.dto.*;
import com.vetcare360.backend.compras.entity.*;
import com.vetcare360.backend.compras.repository.*;
import com.vetcare360.backend.compras.service.CompraService;
import com.vetcare360.products.ProductRepository;
import com.vetcare360.products.entity.ProductEntity;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class CompraServiceTests {

    @Mock
    private CompraRepository compraRepository;

    @Mock
    private CompraDetalleRepository detalleRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private JdbcTemplate jdbcTemplate;

    private CompraService compraService;

    private static final UUID COMPRA_ID =
        UUID.fromString("11111111-1111-4111-8111-111111111111");

    private static final String CLIENTE_ID = "cliente-prueba-1";

    @BeforeEach
    void configurar() {

        compraService = new CompraService(
            compraRepository,
            detalleRepository,
            productRepository,
            entityManager,
            jdbcTemplate
        );
    }

    private CompraRequestDto solicitud(
            Long productoId,
            Integer cantidad) {

        return new CompraRequestDto(
            List.of(
                new CompraItemRequestDto(productoId, cantidad)
            )
        );
    }

    // Metodo auxiliar corregido.
    // findById devuelve Optional<ProductEntity>.
    private Optional<ProductEntity> producto(
            String nombre,
            Double precio) {

        ProductEntity producto = new ProductEntity();

        producto.setName(nombre);
        producto.setPrice(precio);

        return Optional.of(producto);
    }

    private void comprobarError(
            HttpStatus estadoEsperado,
            org.junit.jupiter.api.function.Executable operacion) {

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            operacion
        );

        assertEquals(estadoEsperado, error.getStatusCode());
    }

    // ==========================================
    // 1. AUTENTICACION
    // ==========================================

    @Test
    void clienteNuloDebeResponder401() {

        comprobarError(
            HttpStatus.UNAUTHORIZED,
            () -> compraService.crearCompra(
                null,
                COMPRA_ID,
                solicitud(5L, 1)
            )
        );

        verifyNoInteractions(
            compraRepository,
            detalleRepository,
            productRepository,
            entityManager,
            jdbcTemplate
        );
    }

    @Test
    void clienteVacioDebeResponder401() {

        comprobarError(
            HttpStatus.UNAUTHORIZED,
            () -> compraService.crearCompra(
                " ",
                COMPRA_ID,
                solicitud(5L, 1)
            )
        );
    }

    // ==========================================
    // 2. VALIDACION DE SOLICITUDES
    // ==========================================

    @Test
    void claveNulaDebeResponder400() {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                null,
                solicitud(5L, 1)
            )
        );
    }

    @Test
    void solicitudNulaDebeResponder400() {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                null
            )
        );
    }

    @Test
    void listaNulaDebeResponder400() {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                new CompraRequestDto(null)
            )
        );
    }

    @Test
    void listaVaciaDebeResponder400() {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                new CompraRequestDto(List.of())
            )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1001})
    void cantidadInvalidaDebeResponder400(int cantidad) {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, cantidad)
            )
        );

        verifyNoInteractions(entityManager, jdbcTemplate);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void productoIdInvalidoDebeResponder400(long productoId) {

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(productoId, 1)
            )
        );
    }

    @Test
    void productosDuplicadosDebenResponder400() {

        CompraRequestDto request = new CompraRequestDto(
            List.of(
                new CompraItemRequestDto(5L, 1),
                new CompraItemRequestDto(5L, 2)
            )
        );

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                request
            )
        );

        verifyNoInteractions(entityManager, jdbcTemplate);
    }

    @Test
    void masDe100ProductosDebeResponder400() {

        List<CompraItemRequestDto> items =
            IntStream.rangeClosed(1, 101)
                .mapToObj(i ->
                    new CompraItemRequestDto((long) i, 1)
                )
                .toList();

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                new CompraRequestDto(items)
            )
        );
    }

    // ==========================================
    // 3. PRODUCTOS Y PRECIOS
    // ==========================================

    @Test
    void productoInexistenteDebeResponder404() {

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.empty());

        when(productRepository.findById(999L))
            .thenReturn(Optional.empty());

        comprobarError(
            HttpStatus.NOT_FOUND,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(999L, 1)
            )
        );

        verifyNoInteractions(entityManager);
    }

    @ParameterizedTest
    @ValueSource(doubles = {
        -100.0,
        0.0,
        0.001,
        Double.NaN,
        Double.POSITIVE_INFINITY
    })
    void precioInvalidoDebeResponder409(double precio) {

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.empty());

        when(productRepository.findById(5L))
            .thenReturn(producto("Producto prueba", precio));

        comprobarError(
            HttpStatus.CONFLICT,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, 1)
            )
        );

        verifyNoInteractions(entityManager);
    }

    @Test
    void totalExcesivoDebeResponder400() {

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.empty());

        when(productRepository.findById(5L))
            .thenReturn(
                producto("Producto prueba", 999999999999.0)
            );

        comprobarError(
            HttpStatus.BAD_REQUEST,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, 2)
            )
        );

        verifyNoInteractions(entityManager);
    }

    // ==========================================
    // 4. CREACION Y CALCULO DE COMPRA
    // ==========================================

    @Test
    void crearCompraDebeCalcularTotalYGenerarEvento() {

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.empty());

        when(productRepository.findById(5L))
            .thenReturn(producto("Arena para gato", 8990.0));

        when(productRepository.findById(4L))
            .thenReturn(producto("Churu", 1000.0));

        CompraRequestDto request = new CompraRequestDto(
            List.of(
                new CompraItemRequestDto(5L, 2),
                new CompraItemRequestDto(4L, 3)
            )
        );

        CompraResponseDto respuesta =
            compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                request
            );

        assertEquals(COMPRA_ID, respuesta.id());
        assertEquals(CLIENTE_ID, respuesta.clienteId());
        assertEquals(new BigDecimal("20980.00"), respuesta.total());
        assertEquals("PENDIENTE", respuesta.estado());
        assertEquals("CLP", respuesta.moneda());
        assertTrue(respuesta.simulacion());
        assertEquals(2, respuesta.items().size());

        // Capturar las dos entidades persistidas.
        ArgumentCaptor<Object> persistCaptor =
            ArgumentCaptor.forClass(Object.class);

        verify(entityManager, times(2))
            .persist(persistCaptor.capture());

        List<Object> entidades = persistCaptor.getAllValues();

        assertInstanceOf(CompraEntity.class, entidades.get(0));
        assertInstanceOf(
            CompraEventoOutboxEntity.class,
            entidades.get(1)
        );

        CompraEntity compra = (CompraEntity) entidades.get(0);

        assertEquals(COMPRA_ID, compra.getId());
        assertEquals(CLIENTE_ID, compra.getClienteId());
        assertEquals(
            new BigDecimal("20980.00"),
            compra.getTotal()
        );

        verify(detalleRepository).saveAll(anyList());

        CompraEventoOutboxEntity evento =
            (CompraEventoOutboxEntity) entidades.get(1);

        assertEquals(COMPRA_ID, evento.getCompraId());
        assertEquals("compra.creada", evento.getTipo());

        assertEquals(
            CLIENTE_ID,
            evento.getPayload().get("cliente_id")
        );

        assertEquals(
            COMPRA_ID.toString(),
            evento.getPayload().get("compra_id")
        );

        assertEquals(
            new BigDecimal("20980.00"),
            evento.getPayload().get("total")
        );

        assertEquals(
            "CLP",
            evento.getPayload().get("moneda")
        );

        assertEquals(
            "PENDIENTE",
            evento.getPayload().get("estado")
        );

        assertEquals(
            true,
            evento.getPayload().get("simulacion")
        );

        assertEquals(
            evento.getEventId().toString(),
            evento.getPayload().get("event_id")
        );

        verify(entityManager, times(2)).flush();
    }

    // ==========================================
    // 5. IDEMPOTENCIA
    // ==========================================

    @Test
    void mismaClaveYMismosItemsNoDebenDuplicarCompra() {

        CompraEntity existente = new CompraEntity(
            COMPRA_ID,
            CLIENTE_ID,
            new BigDecimal("8990.00")
        );

        CompraDetalleEntity detalle = new CompraDetalleEntity(
            COMPRA_ID,
            5L,
            "Arena para gato",
            1,
            new BigDecimal("8990.00")
        );

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.of(existente));

        when(detalleRepository
            .findByCompraIdOrderByProductoIdAsc(COMPRA_ID))
            .thenReturn(List.of(detalle));

        CompraResponseDto respuesta =
            compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, 1)
            );

        assertEquals(COMPRA_ID, respuesta.id());

        assertEquals(
            new BigDecimal("8990.00"),
            respuesta.total()
        );

        verifyNoInteractions(
            entityManager,
            productRepository
        );

        verify(detalleRepository, never()).saveAll(anyList());
    }

    @Test
    void mismaClaveConCantidadDistintaDebeResponder409() {

        CompraEntity existente = new CompraEntity(
            COMPRA_ID,
            CLIENTE_ID,
            new BigDecimal("8990.00")
        );

        CompraDetalleEntity detalle = new CompraDetalleEntity(
            COMPRA_ID,
            5L,
            "Arena para gato",
            1,
            new BigDecimal("8990.00")
        );

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.of(existente));

        when(detalleRepository
            .findByCompraIdOrderByProductoIdAsc(COMPRA_ID))
            .thenReturn(List.of(detalle));

        comprobarError(
            HttpStatus.CONFLICT,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, 2)
            )
        );

        verifyNoInteractions(
            entityManager,
            productRepository
        );
    }

    @Test
    void claveDeOtroClienteDebeResponder409() {

        CompraEntity existente = new CompraEntity(
            COMPRA_ID,
            "otro-cliente",
            new BigDecimal("8990.00")
        );

        when(compraRepository.findById(COMPRA_ID))
            .thenReturn(Optional.of(existente));

        comprobarError(
            HttpStatus.CONFLICT,
            () -> compraService.crearCompra(
                CLIENTE_ID,
                COMPRA_ID,
                solicitud(5L, 1)
            )
        );

        verifyNoInteractions(
            entityManager,
            productRepository,
            detalleRepository
        );
    }

    // ==========================================
    // 6. AISLAMIENTO ENTRE CLIENTES
    // ==========================================

    @Test
    void historialDebeFiltrarPorCliente() {

        when(compraRepository
            .findByClienteIdOrderByCreatedAtDesc(CLIENTE_ID))
            .thenReturn(List.of());

        List<CompraResponseDto> resultado =
            compraService.obtenerHistorial(CLIENTE_ID);

        assertTrue(resultado.isEmpty());

        verify(compraRepository)
            .findByClienteIdOrderByCreatedAtDesc(CLIENTE_ID);

        verifyNoInteractions(detalleRepository);
    }

    @Test
    void compraAjenaDebeResponder404() {

        when(compraRepository.findByIdAndClienteId(
            COMPRA_ID,
            CLIENTE_ID
        )).thenReturn(Optional.empty());

        comprobarError(
            HttpStatus.NOT_FOUND,
            () -> compraService.obtenerCompra(
                CLIENTE_ID,
                COMPRA_ID
            )
        );

        verifyNoInteractions(detalleRepository);
    }

    @Test
    void clienteDebeConsultarSuCompra() {

        CompraEntity existente = new CompraEntity(
            COMPRA_ID,
            CLIENTE_ID,
            new BigDecimal("8990.00")
        );

        CompraDetalleEntity detalle = new CompraDetalleEntity(
            COMPRA_ID,
            5L,
            "Arena para gato",
            1,
            new BigDecimal("8990.00")
        );

        when(compraRepository.findByIdAndClienteId(
            COMPRA_ID,
            CLIENTE_ID
        )).thenReturn(Optional.of(existente));

        when(detalleRepository
            .findByCompraIdOrderByProductoIdAsc(COMPRA_ID))
            .thenReturn(List.of(detalle));

        CompraResponseDto respuesta =
            compraService.obtenerCompra(
                CLIENTE_ID,
                COMPRA_ID
            );

        assertEquals(COMPRA_ID, respuesta.id());
        assertEquals(CLIENTE_ID, respuesta.clienteId());

        assertEquals(
            new BigDecimal("8990.00"),
            respuesta.total()
        );

        assertEquals(1, respuesta.items().size());
        assertEquals(5L, respuesta.items().get(0).productoId());
        assertEquals(1, respuesta.items().get(0).cantidad());
    }
}
