package temperatura.model;


public class Medidas {

    private float temperatura;
    private float humedad;

    public Medidas() {
        // constructor vacío OBLIGATORIO
    }

    public float getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(float temperatura) {
        this.temperatura = temperatura;
    }

    public float getHumedad() {
        return humedad;
    }

    public void setHumedad(float humedad) {
        this.humedad = humedad;
    }
}
