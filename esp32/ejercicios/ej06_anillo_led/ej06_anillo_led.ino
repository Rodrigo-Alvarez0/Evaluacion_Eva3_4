/*
 * Ejemplo 6. Anillo NeoPixel en el NodeMCU.
 * Datos del aro -> D1. 5 V y GND común con la base.
 * MODO 1 llena, MODO 2 estela, MODO 3 va y vuelve.
 */

#include <Adafruit_NeoPixel.h>

#define PIN D1
#define NUM_LEDS 16
#define MODO 1

Adafruit_NeoPixel strip(NUM_LEDS, PIN, NEO_GRB + NEO_KHZ800);
int orden[] = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};

void setup() {
  strip.begin();
  strip.show();
  strip.setBrightness(40);
}

void loop() {
  uint32_t color = strip.Color(random(0, 255), random(0, 255), random(0, 255));

  if (MODO == 1) {
    for (int i = 0; i < NUM_LEDS; i++) {
      strip.setPixelColor(orden[i], color);
      strip.show();
      delay(40);
    }
  } else if (MODO == 2) {
    for (int i = 0; i < NUM_LEDS; i++) {
      strip.setPixelColor(orden[i], color);
      strip.setPixelColor(orden[(i + NUM_LEDS - 8) % NUM_LEDS], 0);
      strip.show();
      delay(40);
    }
  } else {
    for (int i = 0; i < NUM_LEDS; i++) {
      strip.setPixelColor(orden[i], color);
      strip.show();
      delay(40);
    }
    color = strip.Color(random(0, 255), random(0, 255), random(0, 255));
    for (int i = NUM_LEDS - 1; i >= 0; i--) {
      strip.setPixelColor(orden[i], color);
      strip.show();
      delay(40);
    }
  }
}
