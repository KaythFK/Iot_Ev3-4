// Prueba del aro NeoPixel: rojo, verde, azul y blanco, y luego un LED que gira.
#include <Adafruit_NeoPixel.h>

#define LED_PIN D2
#define NUM_LEDS 12

Adafruit_NeoPixel aro(NUM_LEDS, LED_PIN, NEO_GRB + NEO_KHZ800);

void llenar(uint8_t r, uint8_t g, uint8_t b, const char* nombre) {
  Serial.println(nombre);
  for (int i = 0; i < NUM_LEDS; i++) aro.setPixelColor(i, aro.Color(r, g, b));
  aro.show();
  delay(1000);
}

void setup() {
  Serial.begin(115200);
  aro.begin();
  aro.setBrightness(80);
  Serial.println("\nPrueba del aro LED");
}

void loop() {
  llenar(255, 0, 0, "Rojo");
  llenar(0, 255, 0, "Verde");
  llenar(0, 0, 255, "Azul");
  llenar(255, 255, 255, "Blanco");
  Serial.println("Giro");
  for (int i = 0; i < NUM_LEDS; i++) {
    aro.clear();
    aro.setPixelColor(i, aro.Color(255, 120, 0));
    aro.show();
    delay(120);
  }
}
