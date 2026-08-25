package temperatura.service;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import temperatura.model.EstadoSistema;
import temperatura.model.Medidas;
import temperatura.model.ModoFuncionamiento;

@Service
public class AireService {

    private final ConsumoAireService consumoAireService;
    private final TelegramService telegramService;

    // Estado del sistema
    private boolean aireEncendido = false;
    private ModoFuncionamiento modo = ModoFuncionamiento.AUTO;
    private Float ultimaTemperatura = null;

    // Rango de confort
    private static final float TEMP_MIN = 22.0f;
    private static final float TEMP_MAX = 26.0f;

    /**
     * Usamos @Lazy en TelegramService para evitar una "dependencia circular" 
     * (AireService usa TelegramService y viceversa).
     */
    public AireService(ConsumoAireService consumoAireService, @Lazy TelegramService telegramService) {
        this.consumoAireService = consumoAireService;
        this.telegramService = telegramService;
    }

    // =====================
    // AUTOMÁTICO (Lógica del ESP32)
    // =====================
    public String procesarMedidas(Medidas medidas) {
        if (modo == ModoFuncionamiento.MANUAL) {
            return "NO_ACTION";
        }

        float temp = medidas.getTemperatura();
        ultimaTemperatura = temp;

        // Fuera del rango → encender
        if ((temp < TEMP_MIN || temp > TEMP_MAX) && !aireEncendido) {
            aireEncendido = true;
            consumoAireService.registrarEncendido();
            telegramService.enviarMensaje("🚀 *Auto-encendido:* La temperatura es de " + temp + "ºC. Supera el límite de confort.");
            return "ON";
        }

        // Dentro del rango → apagar
        if (temp >= TEMP_MIN && temp <= TEMP_MAX && aireEncendido) {
            aireEncendido = false;
            consumoAireService.registrarApagado();
            double gastoTotal = consumoAireService.getConsumoHoy();
            telegramService.enviarMensaje("🧊 *Auto-apagado:* Temperatura ideal alcanzada (" + temp + "ºC). Gasto acumulado hoy: " + String.format("%.2f", gastoTotal) + "€");
            return "OFF";
        }

        return "NO_ACTION";
    }

    // =====================
    // MANUAL (Lógica de Botones/API)
    // =====================
    public String encenderManual() {
        if (!aireEncendido) {
            aireEncendido = true;
            consumoAireService.registrarEncendido();
            telegramService.enviarMensaje("✅ Aire encendido **MANUALMENTE**.");
        }
        modo = ModoFuncionamiento.MANUAL;
        return "ON";
    }

    public String apagarManual() {
        if (aireEncendido) {
            aireEncendido = false;
            consumoAireService.registrarApagado();
            double gastoTotal = consumoAireService.getConsumoHoy();
            telegramService.enviarMensaje("🛑 Aire apagado **MANUALMENTE**. ");
        }
        modo = ModoFuncionamiento.MANUAL;
        return "OFF";
    }

    public String activarAuto() {
        modo = ModoFuncionamiento.AUTO;
        telegramService.enviarMensaje("🤖 Modo **AUTOMÁTICO** activado.");
        return "AUTO";
    }

    // =====================
    // ESTADO UNIFICADO
    // =====================
    public EstadoSistema obtenerEstadoSistema(String infoPresencia) {
        float temp = (ultimaTemperatura != null) ? ultimaTemperatura : -1;
        
        // Sumamos el histórico (días cerrados) + el consumo en tiempo real de hoy
        double total30DiasReal = consumoAireService.getConsumoUltimos30Dias();

        return new EstadoSistema(
            temp,
            aireEncendido ? "ON" : "OFF",
            modo.name(),
            infoPresencia,
            total30DiasReal
        );
    }

    // Getters básicos
    public boolean isAireEncendido() { return aireEncendido; }
    public ModoFuncionamiento getModo() { return modo; }
}