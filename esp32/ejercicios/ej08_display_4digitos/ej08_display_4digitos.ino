/*
 * Ejemplo 8. Display TM1637 en el NodeMCU.
 * CLK -> D5, DIO -> D6. Librería DigitalTube de la guía.
 * MODO 1 muestra 2019. MODO 2 un número al azar.
 */

#include <TM1637.h>

#define CLK D5
#define DIO D6
#define MODO 1

TM1637 display(CLK, DIO);
int8_t digitos[] = {2, 0, 1, 9};

void setup() {
  display.set();
  display.init();
}

void loop() {
  if (MODO == 1) {
    display.display(digitos);
  } else {
    calculaDigitos(random(0, 9999));
    delay(500);
  }
}

void calculaDigitos(int numero) {
  digitos[3] = numero % 10;
  digitos[2] = (numero % 100) / 10;
  digitos[1] = (numero % 1000) / 100;
  digitos[0] = numero / 1000;
  display.display(digitos);
}
