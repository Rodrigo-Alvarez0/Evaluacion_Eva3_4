/*
 * Ejemplo 7. DHT22 en D1 del NodeMCU. Alimentación 3V.
 * Librería DHT sensor library.
 */

#include <DHT.h>

#define DHTPIN D1
#define DHTTYPE DHT22

DHT dht(DHTPIN, DHTTYPE);

void setup() {
  Serial.begin(115200);
  Serial.println("Iniciando...");
  dht.begin();
}

void loop() {
  delay(2000);
  float h = dht.readHumidity();
  float t = dht.readTemperature();
  float f = dht.readTemperature(true);

  if (isnan(h) || isnan(t) || isnan(f)) {
    Serial.println("Fallo al leer el DHT22");
    return;
  }

  Serial.print("Humedad ");
  Serial.print(h);
  Serial.print(" %\tTemperatura: ");
  Serial.print(t);
  Serial.print(" *C ");
  Serial.print(f);
  Serial.println(" *F");
}
