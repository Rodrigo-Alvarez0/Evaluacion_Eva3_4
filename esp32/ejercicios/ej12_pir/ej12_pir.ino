/*
 * Ejemplo 12. PIR en el NodeMCU.
 * Señal del PIR -> D1. LED -> D2, con resistencia de 220 ohm a GND.
 * Alimenta el PIR con el pin VU o 5V de la base si el módulo lo pide, y comparte GND.
 */

const int pirPin = D1;
const int ledPin = D2;
int pirActivo = LOW;

void setup() {
  pinMode(ledPin, OUTPUT);
  pinMode(pirPin, INPUT);
  Serial.begin(115200);
}

void loop() {
  int valor = digitalRead(pirPin);

  if (valor == HIGH) {
    digitalWrite(ledPin, HIGH);
    if (pirActivo == LOW) {
      Serial.println("Sensor activado");
      pirActivo = HIGH;
    }
  } else {
    digitalWrite(ledPin, LOW);
    if (pirActivo == HIGH) {
      Serial.println("Sensor parado");
      pirActivo = LOW;
    }
  }
}
