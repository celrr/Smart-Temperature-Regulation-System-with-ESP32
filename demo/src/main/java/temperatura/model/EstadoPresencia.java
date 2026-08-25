package temperatura.model;

import java.util.List;

public class EstadoPresencia {

    private boolean hayActividad;
    private List<String> dispositivosActivos;

    public EstadoPresencia(boolean hayActividad, List<String> dispositivosActivos) {
        this.hayActividad = hayActividad;
        this.dispositivosActivos = dispositivosActivos;
    }

    public boolean isHayActividad() {
        return hayActividad;
    }

    public List<String> getDispositivosActivos() {
        return dispositivosActivos;
    }

    /**
     * Devuelve un mensaje informativo según el estado
     */
    public String obtenerInfo() {
        if (hayActividad) {
            return "Hay actividad en el despacho";
        }
        return "No hay actividad en el despacho";
    }
}
