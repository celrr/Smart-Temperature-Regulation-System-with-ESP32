package temperatura.service;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Servicio encargado de obtener el precio de la luz desde la API privada de ESIOS (REE).
 * 
 * Funciones principales:
 *  - Llamar a la API con autenticación (x-api-key)
 *  - Parsear el JSON de respuesta
 *  - Obtener el precio correspondiente a una hora concreta
 *  - Convertir €/MWh a €/kWh
 */
@Service
public class PrecioLuzService {

    // Cliente HTTP para realizar peticiones REST
    private final RestTemplate restTemplate = new RestTemplate();

    // Mapper de Jackson para parsear JSON dinámico
    private final ObjectMapper mapper = new ObjectMapper();

    // Token personal de ESIOS (inyectado desde application.properties)
    @Value("${esios.api.token}")
    private String token;

    // URL base del indicador (inyectada desde application.properties)
    @Value("${esios.api.url}")
    private String apiUrl;

    // =========================
    // 💡 PRECIO DE UNA HORA CONCRETA
    // =========================

    /**
     * Devuelve el precio de la luz correspondiente a la hora de la fecha indicada.
     * 
     * @param fechaHora Fecha y hora para la que queremos el precio
     * @return Precio en €/kWh
     */
    public double obtenerPrecioHora(LocalDateTime fechaHora) {

        try {
            // -------------------------
            // 1️⃣ Configurar cabeceras HTTP
            // -------------------------
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json"); // Esperamos JSON
            headers.set("x-api-key", token);            // Autenticación ESIOS

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            // -------------------------
            // 2️⃣ Llamada HTTP a la API
            // -------------------------
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl,
                    HttpMethod.GET,
                    entity,
                    String.class
            );

            // -------------------------
            // 3️⃣ Parseo del JSON
            // -------------------------
            JsonNode root = mapper.readTree(response.getBody());

            // Navegamos hasta indicator.values (array de precios horarios)
            JsonNode values = root
                    .path("indicator")
                    .path("values");

            // -------------------------
            // 4️⃣ Buscar el precio de la hora correspondiente
            // -------------------------
            for (JsonNode v : values) {

                LocalDateTime fechaPrecio = LocalDateTime.parse(
                        v.get("datetime").asText(),
                        DateTimeFormatter.ISO_OFFSET_DATE_TIME
                );

                // Comparamos solo la hora (los precios son horarios)
                if (fechaPrecio.getHour() == fechaHora.getHour()) {

                    // ESIOS devuelve el precio en €/MWh
                    // Convertimos a €/kWh dividiendo entre 1000
                    return v.get("value").asDouble() / 1000.0;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        // Si algo falla, devolvemos 0 para no romper cálculos
        return 0.0;
    }

    // =========================
    // 💡 PRECIO ACTUAL (ATAJO)
    // =========================

    /**
     * Devuelve el precio de la luz de la hora actual.
     * Método de conveniencia.
     */
    public double obtenerPrecioActual() {
        return obtenerPrecioHora(LocalDateTime.now());
    }
}

