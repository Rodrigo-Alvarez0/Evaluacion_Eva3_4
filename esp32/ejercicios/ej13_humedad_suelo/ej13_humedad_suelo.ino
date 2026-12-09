/*
 * Ejemplo 13. Humedad de suelo en el NodeMCU.
 * Salida analógica -> A0. Ese pin acepta hasta 3,3 V.
 * analogRead en esta placa va de 0 a 1023.
 */

const int sensorPin = A0;

void setup() {
  Serial.begin(115200);
}

void loop() {
  int valorHumedad = map(analogRead(sensorPin), 0, 1023, 100, 0);
  Serial.print("Humedad: ");
  Serial.print(valorHumedad);
  Serial.println("%");
  delay(100);
}
