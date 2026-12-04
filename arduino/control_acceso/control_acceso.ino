#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <Adafruit_NeoPixel.h>
#include <Servo.h>
#include <ArduinoJson.h>
#include "secretos.h"

const String API = API_URL;
const String CLAVE = CLAVE_DISPOSITIVO;

#define RST_PIN D3
#define SS_PIN D8
#define LED_PIN D2
#define SERVO_PIN D1
#define NUM_LEDS 12

const int ANGULO_CERRADA = 0;
const int ANGULO_ABIERTA = 90;
const unsigned long TIEMPO_ABIERTA = 10000;
const unsigned long TIEMPO_ROJO = 10000;
const unsigned long INTERVALO_CONSULTA = 1000;

MFRC522 rfid(SS_PIN, RST_PIN);
Adafruit_NeoPixel aro(NUM_LEDS, LED_PIN, NEO_GRB + NEO_KHZ800);
Servo barrera;
WiFiClient cliente;

bool abierta = false;
bool cierreAutomatico = false;
unsigned long momentoApertura = 0;
unsigned long momentoRojo = 0;
unsigned long ultimaConsulta = 0;

void colorAro(uint8_t r, uint8_t g, uint8_t b) {
  for (int i = 0; i < NUM_LEDS; i++) aro.setPixelColor(i, aro.Color(r, g, b));
  aro.show();
}

void colorReposo() {
  colorAro(0, 0, 40);
}

String peticion(const String& url, const String& cuerpo) {
  HTTPClient http;
  http.begin(cliente, url);
  http.setTimeout(4000);
  int codigo;
  if (cuerpo.length() > 0) {
    http.addHeader("Content-Type", "application/x-www-form-urlencoded");
    codigo = http.POST(cuerpo);
  } else {
    codigo = http.GET();
  }
  String respuesta = codigo > 0 ? http.getString() : "";
  http.end();
  return respuesta;
}

void reportarEstado(const char* estado) {
  peticion(API + "/barrera.php", "accion=reportar&clave=" + CLAVE + "&estado=" + estado);
}

void abrirBarrera(bool automatica) {
  colorAro(0, 255, 0);
  barrera.write(ANGULO_ABIERTA);
  abierta = true;
  cierreAutomatico = automatica;
  momentoApertura = millis();
  momentoRojo = 0;
  reportarEstado("ABIERTA");
}

void cerrarBarrera() {
  barrera.write(ANGULO_CERRADA);
  abierta = false;
  cierreAutomatico = false;
  colorReposo();
  reportarEstado("CERRADA");
}

void denegar() {
  colorAro(255, 0, 0);
  momentoRojo = millis();
}

String leerUid() {
  String uid = "";
  for (byte i = 0; i < rfid.uid.size; i++) {
    if (rfid.uid.uidByte[i] < 0x10) uid += "0";
    uid += String(rfid.uid.uidByte[i], HEX);
  }
  uid.toUpperCase();
  return uid;
}

void validarTarjeta(const String& uid) {
  colorAro(255, 160, 0);
  String respuesta = peticion(API + "/validar_acceso.php", "clave=" + CLAVE + "&uid=" + uid);
  JsonDocument doc;
  if (deserializeJson(doc, respuesta)) {
    Serial.println("Sin respuesta de la API: " + respuesta);
    denegar();
    return;
  }
  bool acceso = doc["acceso"] | false;
  Serial.printf("UID %s -> %s (%s)\n", uid.c_str(), acceso ? "PERMITIDO" : "DENEGADO", (const char*)(doc["motivo"] | ""));
  if (acceso) abrirBarrera(true);
  else denegar();
}

void consultarComando() {
  String respuesta = peticion(API + "/barrera.php", "");
  JsonDocument doc;
  if (deserializeJson(doc, respuesta)) return;
  String comando = doc["comando"] | "NINGUNO";
  if (comando == "ABRIR") abrirBarrera(false);
  else if (comando == "PERMITIR") abrirBarrera(true);
  else if (comando == "CERRAR") cerrarBarrera();
  else if (comando == "DENEGAR") {
    denegar();
    reportarEstado(abierta ? "ABIERTA" : "CERRADA");
  }
}

void conectarWifi() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  Serial.print("Conectando a WiFi");
  while (WiFi.status() != WL_CONNECTED) {
    colorAro(40, 40, 0);
    delay(250);
    colorAro(0, 0, 0);
    delay(250);
    Serial.print(".");
  }
  Serial.println("\nIP: " + WiFi.localIP().toString());
}

void setup() {
  Serial.begin(115200);
  SPI.begin();
  rfid.PCD_Init();
  delay(50);
  // Versiones conocidas del RC522 (originales y clones). Otro valor = cables o alimentación
  byte version = rfid.PCD_ReadRegister(MFRC522::VersionReg);
  bool lectorOk = version == 0x88 || version == 0x90 || version == 0x91 || version == 0x92 ||
                  version == 0x12 || version == 0xB2;
  Serial.printf("\nRC522 version: 0x%02X %s\n", version,
                lectorOk ? "-> OK" : "-> NO RESPONDE BIEN, revisar cables y alimentacion");
  aro.begin();
  aro.setBrightness(60);
  barrera.attach(SERVO_PIN);
  barrera.write(ANGULO_CERRADA);
  conectarWifi();
  colorReposo();
  reportarEstado("CERRADA");
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) conectarWifi();

  if (rfid.PICC_IsNewCardPresent() && rfid.PICC_ReadCardSerial()) {
    validarTarjeta(leerUid());
    rfid.PICC_HaltA();
    rfid.PCD_StopCrypto1();
  }

  unsigned long ahora = millis();

  if (abierta && cierreAutomatico && ahora - momentoApertura >= TIEMPO_ABIERTA) cerrarBarrera();

  if (momentoRojo > 0 && ahora - momentoRojo >= TIEMPO_ROJO) {
    momentoRojo = 0;
    if (!abierta) colorReposo();
  }

  if (ahora - ultimaConsulta >= INTERVALO_CONSULTA) {
    ultimaConsulta = ahora;
    consultarComando();
  }
}
