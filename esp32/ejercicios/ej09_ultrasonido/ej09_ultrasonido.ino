/*
 * Ejemplo 9. HC-SR04 en el NodeMCU.
 * Trigger -> D1, Echo -> D2.
 * Echo sale a 5 V y los pines del NodeMCU no lo soportan.
 * Pon 1 k ohm entre Echo y D2, y 2 k ohm entre D2 y GND.
 */

const int trigger = D1;
const int echo = D2;

void setup() {
  Serial.begin(115200);
  pinMode(trigger, OUTPUT);
  pinMode(echo, INPUT);
  digitalWrite(trigger, LOW);
}

void loop() {
  digitalWrite(trigger, HIGH);
  delayMicroseconds(10);
  digitalWrite(trigger, LOW);

  long duracion = pulseIn(echo, HIGH, 30000);
  long distancia = duracion / 59;

  Serial.print("Distancia: ");
  Serial.print(distancia);
  Serial.println(" cm");
  delay(500);
}
