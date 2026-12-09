/*
 * Ejemplo 1 en el NodeMCU de la foto.
 * Placa: NodeMCU 1.0 (ESP-12E Module).
 * LED con resistencia de 220 ohm: pata larga -> D1, pata corta -> GND.
 * La base solo entrega 3,3 V por el pin 3V.
 */

const int ledPin = D1;

void setup() {
  pinMode(ledPin, OUTPUT);
  digitalWrite(ledPin, HIGH);
}

void loop() {
}
