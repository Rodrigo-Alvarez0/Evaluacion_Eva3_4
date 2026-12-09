/*
 * Ejemplo 3. Escribe un dígito del 1 al 9 en el monitor serie (115200).
 * LED en D1 del NodeMCU.
 */

const int ledPin = D1;

void setup() {
  Serial.begin(115200);
  pinMode(ledPin, OUTPUT);
}

void loop() {
  if (Serial.available() > 0) {
    char opcion = Serial.read();
    if (opcion >= '1' && opcion <= '9') {
      Serial.println(opcion);
      opcion -= '0';
      for (int i = 0; i < opcion; i++) {
        digitalWrite(ledPin, HIGH);
        delay(500);
        digitalWrite(ledPin, LOW);
        delay(500);
      }
    }
  }
}
