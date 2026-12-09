/*
 * Ejemplo 15. RC522 en el NodeMCU Base de la foto.
 * Placa: NodeMCU 1.0 (ESP-12E Module).
 *   SDA  -> D2
 *   SCK  -> D5
 *   MOSI -> D7
 *   MISO -> D6
 *   RST  -> D1
 *   GND  -> GND
 *   3.3V -> 3V
 *   IRQ no se conecta.
 * VALIDAR en false imprime el UID. En true compara con tarjetaValida.
 */

#include <SPI.h>
#include <MFRC522.h>

const bool VALIDAR = false;
byte tarjetaValida[4] = {0x40, 0x94, 0xCD, 0xA3};

MFRC522 lector(D2, D1);

bool igual(byte* a, byte* b, int largo) {
  for (int i = 0; i < largo; i++) {
    if (a[i] != b[i]) return false;
  }
  return true;
}

void imprimirUid(byte* buffer, byte largo) {
  for (byte i = 0; i < largo; i++) {
    Serial.print(buffer[i] < 0x10 ? " 0" : " ");
    Serial.print(buffer[i], HEX);
  }
}

void setup() {
  Serial.begin(115200);
  SPI.begin();
  lector.PCD_Init();
  Serial.println("Acerca una tarjeta o llavero");
}

void loop() {
  if (!lector.PICC_IsNewCardPresent() || !lector.PICC_ReadCardSerial()) {
    delay(50);
    return;
  }

  if (VALIDAR) {
    if (igual(lector.uid.uidByte, tarjetaValida, 4)) Serial.println("Tarjeta valida");
    else Serial.println("Tarjeta invalida");
  } else {
    Serial.print("Card UID:");
    imprimirUid(lector.uid.uidByte, lector.uid.size);
    Serial.println();
  }

  lector.PICC_HaltA();
  delay(250);
}
