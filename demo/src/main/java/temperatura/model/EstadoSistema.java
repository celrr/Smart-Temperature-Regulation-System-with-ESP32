package temperatura.model;

public class EstadoSistema {
    private float temperatura;
    private String estadoAire;
    private String modo;
    private String infoPresencia;
    private double consumoMensual; // <--- Nuevo campo

    public EstadoSistema(float temperatura, String estadoAire, String modo, String infoPresencia, double consumoMensual) {
        this.temperatura = temperatura;
        this.estadoAire = estadoAire;
        this.modo = modo;
        this.infoPresencia = infoPresencia;
        this.consumoMensual = consumoMensual;
    }

    // Getters
    public float getTemperatura() { return temperatura; }
    public String getEstadoAire() { return estadoAire; }
    public String getModo() { return modo; }
    public String getInfoPresencia() { return infoPresencia; }
    public double getConsumoMensual() { return consumoMensual; } // Getter
}