// ============================================================
// mibot_completo.ino
// ESP32 = solo "sensor + mando IR". Toda la lógica de decisión
// (umbrales, modo manual/auto, Telegram) vive en el servidor
// Spring Boot. Este sketch:
//   1) Mide temperatura/humedad y las manda al servidor (POST /medidas)
//   2) Consulta el estado que decide el servidor (GET /estado)
//   3) Si el estado ha cambiado desde la última vez, dispara la
//      señal IR correspondiente (ON u OFF) capturada del mando real
// ============================================================

#include <WiFi.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>   // Library Manager -> "ArduinoJson" (Benoit Blanchon)
#include <IRremote.hpp>
#include "DHT.h"
#include "config.h"        // aquí van: ssid, password, serverUrl

// ---- SENSOR DHT ----
#define DHTPIN 12
#define DHTTYPE DHT11
DHT dht(DHTPIN, DHTTYPE);

// ---- EMISOR IR ----
#define IR_LED_PIN 4          // mismo pin que ya tenías comentado en el sketch viejo
#define IR_FRECUENCIA_KHZ 38  // frecuencia típica de mandos por infrarrojos

// ---- SEÑALES CAPTURADAS DEL MANDO (de tus archivos senialON.ino / senialOFF.ino) ----
const uint16_t rawDataON[131] = {
  3500, 1750, 450, 400, 450, 1300, 450, 400, 450, 450,
  400, 450, 450, 400, 450, 450, 450, 400, 400, 450,
  450, 450, 400, 450, 400, 450, 450, 450, 400, 1300,
  450, 450, 400, 450, 400, 500, 400, 450, 400, 450,
  450, 450, 400, 450, 400, 1350, 400, 1300, 400, 1350,
  400, 450, 400, 450, 450, 1300, 400, 450, 450, 450,
  400, 450, 400, 450, 450, 450, 400, 450, 400, 500,
  400, 450, 400, 450, 450, 450, 400, 450, 400, 450,
  450, 450, 400, 450, 400, 450, 450, 450, 400, 450,
  400, 450, 450, 450, 400, 450, 400, 500, 400, 450,
  400, 450, 450, 450, 400, 450, 400, 450, 450, 450,
  400, 450, 400, 500, 400, 450, 400, 1300, 450, 1300,
  400, 450, 450, 450, 400, 450, 400, 450, 450, 450,
  400
};

const uint16_t rawDataOFF[131] = {
  3450, 1750, 450, 450, 400, 1300, 450, 450, 400, 450,
  400, 450, 450, 450, 400, 450, 400, 450, 450, 450,
  400, 450, 400, 450, 450, 450, 400, 450, 450, 1300,
  400, 450, 400, 450, 450, 450, 450, 400, 450, 450,
  400, 450, 400, 450, 450, 1300, 400, 1300, 450, 1300,
  400, 450, 450, 450, 400, 1300, 450, 450, 400, 450,
  400, 450, 450, 450, 400, 450, 450, 400, 450, 450,
  400, 450, 400, 450, 450, 450, 400, 450, 450, 400,
  450, 450, 400, 450, 450, 450, 400, 450, 450, 400,
  450, 450, 400, 450, 400, 450, 450, 450, 450, 400,
  450, 400, 450, 450, 400, 450, 400, 450, 450, 450,
  450, 400, 450, 450, 400, 450, 400, 1350, 400, 1300,
  450, 400, 450, 450, 400, 450, 400, 450, 450, 450,
  400
};

// ---- TEMPORIZACIÓN ----
const unsigned long INTERVALO_MS = 10000UL; // cada 10s: mide + sincroniza estado
unsigned long ultimoCiclo = 0;

// ---- ÚLTIMO ESTADO CONOCIDO (para no repetir la señal IR sin necesidad) ----
String ultimoEstadoConocido = ""; // vacío = todavía no sincronizado con el servidor

void setup() {
  Serial.begin(115200);
  dht.begin();

  IrSender.begin(IR_LED_PIN, ENABLE_LED_FEEDBACK);

  WiFi.begin(ssid, password);
  Serial.print("Conectando a WiFi");
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println("\nConectado! IP local: " + WiFi.localIP().toString());
}

void loop() {
  unsigned long ahora = millis();
  if (ahora - ultimoCiclo >= INTERVALO_MS) {
    ultimoCiclo = ahora;
    enviarMedidas();
    sincronizarEstadoAire();
  }
}

// ==========================================
// 1) MEDIR Y ENVIAR AL SERVIDOR
// ==========================================
void enviarMedidas() {
  float temp = dht.readTemperature();
  float hum = dht.readHumidity();

  if (isnan(temp) || isnan(hum)) {
    Serial.println("⚠️ Error leyendo el sensor DHT11");
    return;
  }

  HTTPClient http;
  http.begin(String(serverUrl) + "/api/esp32/medidas");
  http.addHeader("Content-Type", "application/json");

  String body = "{\"temperatura\":" + String(temp, 1) + ",\"humedad\":" + String(hum, 1) + "}";
  int codigo = http.POST(body);

  if (codigo > 0) {
    Serial.println("📤 Medidas enviadas (" + String(temp, 1) + "C, " + String(hum, 1) + "%). Respuesta: " + http.getString());
  } else {
    Serial.println("❌ Error enviando medidas: " + http.errorToString(codigo));
  }
  http.end();
}

// ==========================================
// 2) CONSULTAR ESTADO REAL DECIDIDO POR EL SERVIDOR
//    (cubre tanto los cambios automáticos como los manuales
//    hechos desde Telegram, porque /estado refleja SIEMPRE
//    el estado actual, venga de donde venga la decisión)
// ==========================================
void sincronizarEstadoAire() {
  HTTPClient http;
  http.begin(String(serverUrl) + "/api/esp32/estado");
  int codigo = http.GET();

  if (codigo != 200) {
    Serial.println("❌ Error consultando /estado (código " + String(codigo) + ")");
    http.end();
    return;
  }

  String payload = http.getString();
  http.end();

  StaticJsonDocument<256> doc;
  DeserializationError err = deserializeJson(doc, payload);
  if (err) {
    Serial.println("❌ Error parseando JSON de /estado");
    return;
  }

  String estadoServidor = doc["estadoAire"].as<String>(); // "ON" o "OFF"

  if (ultimoEstadoConocido == "") {
    // Primera vez tras el arranque: solo memorizamos, NO disparamos IR
    // (para no encender/apagar el aire "a ciegas" si ya estaba en ese estado físicamente)
    ultimoEstadoConocido = estadoServidor;
    Serial.println("🔄 Estado inicial sincronizado: " + estadoServidor);
    return;
  }

  if (estadoServidor != ultimoEstadoConocido) {
    if (estadoServidor == "ON") {
      enviarSenalOn();
    } else {
      enviarSenalOff();
    }
    ultimoEstadoConocido = estadoServidor;
  }
}

// ==========================================
// 3) DISPARO DE LAS SEÑALES IR CAPTURADAS
// ==========================================
void enviarSenalOn() {
  IrSender.sendRaw(rawDataON, sizeof(rawDataON) / sizeof(rawDataON[0]), IR_FRECUENCIA_KHZ);
  Serial.println("📡 Señal IR ON enviada al aire");
}

void enviarSenalOff() {
  IrSender.sendRaw(rawDataOFF, sizeof(rawDataOFF) / sizeof(rawDataOFF[0]), IR_FRECUENCIA_KHZ);
  Serial.println("📡 Señal IR OFF enviada al aire");
}
