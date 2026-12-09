/*
 * Ejemplo 5. LED RGB en el NodeMCU.
 * Rojo D1, verde D2, azul D5. Resistencia de 220 ohm en cada color.
 * MODO 1 azul fijo. MODO 2 color al azar.
 * En el ESP8266 analogWrite va de 0 a 1023; analogWriteRange(255) lo deja como la guía.
 */

const int ledRojo = D1;
const int ledVerde = D2;
const int ledAzul = D5;
const int MODO = 1;

void setup() {
  Serial.begin(115200);
  analogWriteRange(255);
  pinMode(ledRojo, OUTPUT);
  pinMode(ledVerde, OUTPUT);
  pinMode(ledAzul, OUTPUT);
}

void loop() {
  if (MODO == 1) {
    color(0, 0, 255);
    delay(500);
  } else {
    color(random(0, 255), random(0, 255), random(0, 255));
    delay(500);
  }
}

void color(int r, int g, int b) {
  analogWrite(ledRojo, 255 - r);
  analogWrite(ledVerde, 255 - g);
  analogWrite(ledAzul, 255 - b);
}
