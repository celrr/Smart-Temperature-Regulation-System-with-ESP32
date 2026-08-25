package temperatura.service;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import temperatura.model.EstadoPresencia;

@Service
public class presenciaService {

    private static final String[] DISPOSITIVOS = {
            "192.168.1.128",
            "192.168.1.134",
            "192.168.1.22"
    };

    private static final int TIMEOUT_MS = 400;

    private boolean hayActividad = false;

    public EstadoPresencia comprobarPresencia() {

        List<String> activos = new ArrayList<>();
        hayActividad = false;

        for (String ip : DISPOSITIVOS) {
            if (ping(ip)) {
                activos.add(ip);
                hayActividad = true;
            }
        }

        return new EstadoPresencia(hayActividad, activos);
    }

    public boolean hayActividad() {
        return hayActividad;
    }

    private boolean ping(String ip) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            return address.isReachable(TIMEOUT_MS);
        } catch (Exception e) {
            return false;
        }
    }
}
