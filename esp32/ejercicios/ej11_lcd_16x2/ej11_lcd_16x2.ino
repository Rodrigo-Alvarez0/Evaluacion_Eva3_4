/*
 * Ejemplo 11. LCD 16x2 I2C en el NodeMCU.
 * SDA -> D2, SCL -> D1. Algunos módulos usan 0x27 en vez de 0x3F.
 * MODO 1 cuenta segundos. MODO 2 desplaza el texto.
 */

#include <Wire.h>
#include <LiquidCrystal_I2C.h>

#define MODO 1

LiquidCrystal_I2C lcd(0x3F, 16, 2);

void setup() {
  Wire.begin(D2, D1);
  lcd.init();
  lcd.backlight();
  if (MODO == 1) {
    lcd.print("Taller NodeMCU");
  } else {
    lcd.setCursor(10, 0);
    lcd.print("TALLER DE ARDUINO - 2019");
    lcd.setCursor(4, 1);
    lcd.print("AREA INFORMATICA Y TELECOMUNICACIONES");
  }
}

void loop() {
  if (MODO == 1) {
    lcd.setCursor(0, 1);
    lcd.print(millis() / 1000);
    lcd.print(" Segundos");
    delay(100);
  } else {
    lcd.scrollDisplayLeft();
    delay(500);
  }
}
