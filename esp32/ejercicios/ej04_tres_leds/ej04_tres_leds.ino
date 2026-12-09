/*
 * Ejemplo 4. Tres LED en el NodeMCU.
 * Verde D1, amarillo D2, rojo D5. Cada uno con resistencia de 220 ohm a GND.
 */

const int ledVerde = D1;
const int ledAmarillo = D2;
const int ledRojo = D5;

void setup() {
  Serial.begin(115200);
  pinMode(ledVerde, OUTPUT);
  pinMode(ledAmarillo, OUTPUT);
  pinMode(ledRojo, OUTPUT);
}

void loop() {
  digitalWrite(ledRojo, HIGH);
  delay(100);
  digitalWrite(ledRojo, LOW);
  delay(100);
  digitalWrite(ledAmarillo, HIGH);
  delay(100);
  digitalWrite(ledAmarillo, LOW);
  delay(100);
  digitalWrite(ledVerde, HIGH);
  delay(100);
  digitalWrite(ledVerde, LOW);
  delay(100);
}
