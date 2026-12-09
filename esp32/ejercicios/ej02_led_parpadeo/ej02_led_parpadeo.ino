/*
 * Ejemplo 2. Parpadeo. LED en D1 del NodeMCU.
 * Placa: NodeMCU 1.0 (ESP-12E Module). Monitor serie 115200.
 */

const int ledPin = D1;

void setup() {
  Serial.begin(115200);
  pinMode(ledPin, OUTPUT);
}

void loop() {
  digitalWrite(ledPin, HIGH);
  delay(1000);
  digitalWrite(ledPin, LOW);
  delay(1000);
}
