/*
 * Ejemplo 10. Buzzer pasivo en D1 del NodeMCU, el otro terminal a GND.
 * MODO 1 alterna notas. MODO 2 recorre la escala.
 */

const int pinBuzzer = D1;
const int tonos[] = {261, 277, 294, 311, 330, 349, 370, 392, 415, 440, 466, 494};
const int cantidadTonos = sizeof(tonos) / sizeof(tonos[0]);
const int MODO = 1;

void setup() {
}

void loop() {
  if (MODO == 1) {
    tone(pinBuzzer, 440);
    delay(1000);
    noTone(pinBuzzer);
    delay(500);
    tone(pinBuzzer, 523, 300);
    delay(500);
  } else {
    for (int i = 0; i < cantidadTonos; i++) {
      tone(pinBuzzer, tonos[i]);
      delay(1000);
    }
    noTone(pinBuzzer);
    delay(1000);
  }
}
