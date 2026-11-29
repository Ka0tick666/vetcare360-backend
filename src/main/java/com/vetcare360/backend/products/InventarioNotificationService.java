package com.vetcare360.products;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Map;

@Service
public class InventarioNotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    InventarioNotificationService.class
            );

    @Value("${aws.sns.topic-arn}")
    private String topicArn;

    @Value("${aws.region}")
    private String awsRegion;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void notificarCambio(InventarioEvent evento) {

        String mensaje = switch (evento.accion()) {
            case "CREADO" ->
                    "Nuevo producto agregado: " + evento.nombre();

            case "ACTUALIZADO" ->
                    "Producto actualizado: " + evento.nombre();

            case "ELIMINADO" ->
                    "Producto eliminado: " + evento.nombre();

            default ->
                    "Modificacion de inventario: " + evento.nombre();
        };

        try (SnsClient snsClient = SnsClient.builder()
                .region(Region.of(awsRegion))
                .overrideConfiguration(config -> config
                        .apiCallTimeout(Duration.ofSeconds(8))
                        .apiCallAttemptTimeout(Duration.ofSeconds(4)))
                .build()) {

            String payload = objectMapper.writeValueAsString(
                    Map.of(
                            "event_id", evento.eventId(),
                            "type", "informe",
                            "mensaje", mensaje,
                            "accion", evento.accion(),
                            "producto_id", evento.productoId(),
                            "producto", evento.nombre(),
                            "precio", evento.precio(),
                            "stock", evento.stock()
                    )
            );

            var response = snsClient.publish(
                    PublishRequest.builder()
                            .topicArn(topicArn)
                            .message(payload)
                            .build()
            );

            log.info(
                    "Informe publicado. Evento: {}, SNS: {}",
                    evento.eventId(),
                    response.messageId()
            );

        } catch (Exception e) {
            log.error(
                    "No se pudo publicar el informe de inventario. Evento: {}",
                    evento.eventId(),
                    e
            );
        }
    }
}