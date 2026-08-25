package temperatura.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import temperatura.model.EstadoPresencia;
import temperatura.model.EstadoSistema;
import temperatura.model.Medidas;
import temperatura.service.AireService;
import temperatura.service.presenciaService;
import temperatura.service.ConsumoAireService;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/esp32")
public class Esp32Controller {

    private final AireService aireService;
    private final presenciaService presenciaService;
    private final ConsumoAireService consumoAireService; // Inyectamos el servicio de consumo

    public Esp32Controller(AireService aireService, presenciaService presenciaService, ConsumoAireService consumoAireService) {
        this.aireService = aireService;
        this.presenciaService = presenciaService;
        this.consumoAireService = consumoAireService;
    }

    // ==========================================
    // CONTROL MANUAL Y AUTOMÁTICO
    // ==========================================

    @PostMapping("/manual/on")
    public ResponseEntity<String> manualOn() {
        return ResponseEntity.ok(aireService.encenderManual());
    }

    @PostMapping("/manual/off")
    public ResponseEntity<String> manualOff() {
        return ResponseEntity.ok(aireService.apagarManual());
    }

    @PostMapping("/manual/auto")
    public ResponseEntity<String> auto() {
        return ResponseEntity.ok(aireService.activarAuto());
    }

    // ==========================================
    // RECEPCIÓN DE DATOS (ESP32)
    // ==========================================

    @PostMapping("/medidas")
    public ResponseEntity<String> recibirMedidas(@RequestBody Medidas medidas) {
        String resultado = aireService.procesarMedidas(medidas);
        return ResponseEntity.ok(resultado);
    }

    // ==========================================
    // CONSULTA DE ESTADO Y PRESENCIA
    // ==========================================

    @GetMapping("/estado")
    public ResponseEntity<EstadoSistema> estado() {
        // 1. Obtenemos el objeto completo de presencia (hace los pings)
        EstadoPresencia presencia = presenciaService.comprobarPresencia();
        
        // 2. Extraemos el mensaje descriptivo con el método de tu modelo
        String mensaje = presencia.obtenerInfo();
        
        // 3. Generamos el estado del sistema unificado
        EstadoSistema estadoCompleto = aireService.obtenerEstadoSistema(mensaje);
        
        return ResponseEntity.ok(estadoCompleto);
    }

    @GetMapping("/presencia")
    public ResponseEntity<EstadoPresencia> comprobarPresencia() {
        EstadoPresencia estado = presenciaService.comprobarPresencia();
        return ResponseEntity.ok(estado);
    }

    // ==========================================
    // 📊 ENDPOINTS DE CONSUMO (FASE 6)
    // ==========================================

    /**
     * Gasto acumulado del día de hoy en Euros.
     */
    @GetMapping("/consumo/diario")
    public ResponseEntity<Double> consumoDiario() {
        return ResponseEntity.ok(consumoAireService.getConsumoHoy());
    }

    /**
     * Histórico de los últimos 30 días (Fecha -> Euros).
     */
    @GetMapping("/consumo/historico")
    public ResponseEntity<Map<LocalDate, Double>> consumoHistorico() {
        return ResponseEntity.ok(consumoAireService.getConsumoDiario());
    }

    /**
     * Suma total de gasto de los últimos 30 días.
     */
    @GetMapping("/consumo/mensual")
    public ResponseEntity<Double> consumoMensual() {
        return ResponseEntity.ok(consumoAireService.getConsumoUltimos30Dias());
    }
}