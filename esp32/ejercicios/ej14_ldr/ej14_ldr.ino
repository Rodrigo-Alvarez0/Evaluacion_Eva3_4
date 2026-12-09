/*
 * Ejemplo 14. LDR en el NodeMCU.
 * Divisor de la fotorresistencia -> A0. LED -> D1.
 * Umbral 100, igual que la guía, porque A0 de esta base lee de 0 a 1023.
 */

const int ledPin = D1;
const int ldrPin = A0;
const int umbral = 100;

void setup() {
  pinMode(ledPin, OUTPUT);
  Serial.begin(115200);
}

void loop() {
  int luz = analogRead(ldrPin);
  Serial.println(luz);
  digitalWrite(ledPin, luz > umbral ? HIGH : LOW);
  delay(100);
}
