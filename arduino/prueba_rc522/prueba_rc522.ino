// Prueba del lector RC522: imprime la versión cada medio segundo.
// Sirve para mover los cables uno por uno y ver en vivo cuándo el lector responde.
#include <SPI.h>
#include <MFRC522.h>

#define RST_PIN D3
#define SS_PIN D8

MFRC522 rfid(SS_PIN, RST_PIN);

bool versionValida(byte v) {
  return v == 0x88 || v == 0x90 || v == 0x91 || v == 0x92 || v == 0x12 || v == 0xB2;
}

void setup() {
  Serial.begin(115200);
  delay(200);
  SPI.begin();
  rfid.PCD_Init();
  Serial.println("\nPrueba RC522: mueve los cables uno por uno y mira el valor");
}

void loop() {
  byte v = rfid.PCD_ReadRegister(MFRC522::VersionReg);
  if (!versionValida(v)) {
    Serial.printf("Version: 0x%02X -> sin respuesta\n", v);
    rfid.PCD_Init();  // por si el lector recién recibió corriente
    delay(500);
    return;
  }
  if (rfid.PICC_IsNewCardPresent() && rfid.PICC_ReadCardSerial()) {
    Serial.print("Version OK. Tarjeta UID: ");
    for (byte i = 0; i < rfid.uid.size; i++) Serial.printf("%02X", rfid.uid.uidByte[i]);
    Serial.println();
    rfid.PICC_HaltA();
  } else {
    Serial.printf("Version: 0x%02X -> OK, acerca una tarjeta\n", v);
  }
  delay(500);
}
