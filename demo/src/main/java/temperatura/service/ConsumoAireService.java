package temperatura.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ConsumoAireService {

    private static final double POTENCIA_AIRE_KW = 2.5; 
    private LocalDateTime acEncendidoDesde; // Si es distinto de null, el aire está encendido
    private double consumoAcumuladoHoy = 0.0; // Suma de sesiones ya cerradas hoy
    
    private final Map<LocalDate, Double> consumoDiario = new LinkedHashMap<>();
    private final PrecioLuzService precioLuzService;

    public ConsumoAireService(PrecioLuzService precioLuzService) {
        this.precioLuzService = precioLuzService;
    }

    // ==========================================
    // LÓGICA DE REGISTRO (Llamada desde AireService)
    // ==========================================

    public void registrarEncendido() {
        // Pica el reloj si no estaba ya encendido
        if (this.acEncendidoDesde == null) {
            this.acEncendidoDesde = LocalDateTime.now();
        }
    }

    public void registrarApagado() {
        if (this.acEncendidoDesde != null) {
            // Al apagar, sumamos definitivamente el gasto de la última sesión
            this.consumoAcumuladoHoy += calcularGastoEntreTramos(this.acEncendidoDesde, LocalDateTime.now());
            this.acEncendidoDesde = null; 
        }
    }

    /**
     * Lógica compartida para calcular el coste basado en tramos horarios de la luz.
     */
    private double calcularGastoEntreTramos(LocalDateTime inicio, LocalDateTime fin) {
        double gastoTotal = 0.0;
        LocalDateTime cursor = inicio;

        while (cursor.isBefore(fin)) {
            // Calculamos el inicio de la siguiente hora
            LocalDateTime siguienteHora = cursor.plusHours(1).withMinute(0).withSecond(0).withNano(0);
            
            // Si la siguiente hora se pasa del final de la sesión, el límite es el fin de la sesión
            LocalDateTime limiteTramo = siguienteHora.isAfter(fin) ? fin : siguienteHora;

            // Diferencia en horas decimales (ej: 0.5 para 30 min)
            double horas = Duration.between(cursor, limiteTramo).toSeconds() / 3600.0;
            double precioHoraKwh = precioLuzService.obtenerPrecioHora(cursor);

            // Fórmula: Potencia(kW) * Tiempo(h) * Precio(€/kWh)
            gastoTotal += (horas * POTENCIA_AIRE_KW * precioHoraKwh);
            
            cursor = limiteTramo;
        }
        return gastoTotal;
    }

    // ==========================================
    // MÉTODOS PARA EL CONTROLLER (TIEMPO REAL)
    // ==========================================

    /**
     * Devuelve el consumo total de hoy:
     * Lo acumulado en sesiones cerradas + lo que lleva gastado la sesión actual (si está ON)
     */
    public double getConsumoHoy() {
        double gastoSesionActual = 0.0;
        if (this.acEncendidoDesde != null) {
            gastoSesionActual = calcularGastoEntreTramos(this.acEncendidoDesde, LocalDateTime.now());
        }
        return consumoAcumuladoHoy + gastoSesionActual;
    }

    public Map<LocalDate, Double> getConsumoDiario() {
        return consumoDiario;
    }

    /**
     * Suma de los últimos 30 días + lo que llevamos de hoy (tiempo real)
     */
    public double getConsumoUltimos30Dias() {
        double historico = consumoDiario.values().stream().mapToDouble(Double::doubleValue).sum();
        return historico + getConsumoHoy();
    }

    // ==========================================
    // CIERRE DEL DÍA (Automático)
    // ==========================================

    @Scheduled(cron = "59 59 23 * * *")
    public void cerrarDia() {
        // Al cerrar el día, si el aire sigue encendido, calculamos el gasto hasta este momento
        double totalDiaFinal = getConsumoHoy();
        
        consumoDiario.put(LocalDate.now(), totalDiaFinal);
        
        // Si el aire sigue encendido, reiniciamos el contador 'desde' a las 00:00 del nuevo día
        if (this.acEncendidoDesde != null) {
            this.acEncendidoDesde = LocalDateTime.now();
        }
        
        consumoAcumuladoHoy = 0.0;

        // Limpieza de histórico para mantener solo 30 días
        if (consumoDiario.size() > 30) {
            LocalDate primerDia = consumoDiario.keySet().iterator().next();
            consumoDiario.remove(primerDia);
        }
    }
}