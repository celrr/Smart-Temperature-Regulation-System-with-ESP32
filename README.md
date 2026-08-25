# SPRING_MEDIDAS

Sistema de control del aire acondicionado del despacho: mide temperatura/humedad con un ESP32, decide cuándo encender o apagar el aire (por umbral de temperatura o de forma manual), calcula el gasto eléctrico real usando el precio horario de la luz (ESIOS/REE), y todo se controla desde un bot de Telegram.

## Arquitectura

- **`demo/`** — Backend en Spring Boot (Java 17). Es el "cerebro": recibe las medidas del ESP32, decide encender/apagar, expone una API REST (`/api/esp32/...`), calcula el consumo eléctrico y gestiona el bot de Telegram (menú, comandos, mensajes automáticos).
- **`esp32/`** — Sketch de Arduino para el ESP32. Solo mide temperatura/humedad (sensor DHT11), las envía al servidor, consulta el estado que decide el servidor, y dispara la señal infrarroja real (ON/OFF) capturada del mando del aire.

## Puesta en marcha

### 1. Servidor (`demo/`)

Copia la plantilla de credenciales y rellena tus valores reales:

```
cp demo/src/main/resources/application-secrets.properties.example demo/src/main/resources/application-secrets.properties
```

Rellena ahí tu token de ESIOS, el usuario/token de tu bot de Telegram (creado con [@BotFather](https://t.me/BotFather)) y tu chat ID. Ese archivo está en `.gitignore` y nunca se sube a Git.

Arranca el servidor:

```
cd demo
./mvnw spring-boot:run
```

### 2. ESP32 (`esp32/`)

Copia la plantilla de configuración del sketch:

```
cp esp32/mibot_completo/config.h.example esp32/mibot_completo/config.h
```

Rellena tu WiFi y la IP local donde corre el servidor. Abre `mibot_completo.ino` con el Arduino IDE, instala las librerías `IRremote`, `DHT sensor library` y `ArduinoJson`, y sube el sketch.

## Seguridad

Ningún token ni contraseña va en los archivos que se suben a Git — todos los `.example` son plantillas sin datos reales. Si alguna vez algún token real llega a subirse a un repositorio (aunque sea por error o en un commit antiguo), regenéralo inmediatamente: el token del bot desde @BotFather (`/revoke`) y el de ESIOS desde tu cuenta de REE.
