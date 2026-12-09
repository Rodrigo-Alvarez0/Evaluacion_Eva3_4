#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <ArduinoJson.h>

// WiFi
const char* ssid = "J3tbl4k";
const char* password = "qwerty123";
const char* API_URL = "http://18.213.117.245/acceso.php";

// RC522 en la caja blanca: SDA D2, SCK D5, MOSI D7, MISO D6, RST D1, GND GND, 3.3V 3V
MFRC522 lector(D2, D1);
String ultimoUid = "";
unsigned long ultimaLectura = 0;

String postForm(const String& cuerpo) {
  if (WiFi.status() != WL_CONNECTED) return "";
  WiFiClient cliente;
  HTTPClient http;
  http.setTimeout(4000);
  if (!http.begin(cliente, API_URL)) return "";
  http.addHeader("Content-Type", "application/x-www-form-urlencoded");
  int codigo = http.POST(cuerpo);
  String respuesta = codigo > 0 ? http.getString() : "";
  http.end();
  return respuesta;
}

String uidDe(MFRC522::Uid uid) {
  String codigo = "";
  for (byte i = 0; i < uid.size; i++) {
    if (uid.uidByte[i] < 0x10) codigo += "0";
    codigo += String(uid.uidByte[i], HEX);
  }
  codigo.toUpperCase();
  return codigo;
}

void validar(const String& uid) {
  Serial.println("Tarjeta: " + uid);
  String respuesta = postForm("accion=validar_rfid&codigo=" + uid);
  StaticJsonDocument<512> doc;
  if (deserializeJson(doc, respuesta)) {
    Serial.println("Sin respuesta de la API.");
    return;
  }
  const char* resultado = doc["resultado"] | "";
  const char* nombre = doc["nombre"] | "Desconocido";
  if (strcmp(resultado, "PERMITIDO") == 0) {
    Serial.print("Acceso valido: ");
    Serial.println(nombre);
  } else {
    Serial.print("Acceso fallido: ");
    Serial.println(nombre);
  }
}

void setup() {
  Serial.begin(115200);
  delay(10);

  SPI.begin();
  lector.PCD_Init();

  Serial.println();
  Serial.print("Conectando a ");
  Serial.println(ssid);
  WiFi.mode(WIFI_STA);
  WiFi.begin(ssid, password);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println("");
  Serial.println("WiFi conectado");
  Serial.print("Direccion IP: ");
  Serial.println(WiFi.localIP());
  Serial.println("Acerca una tarjeta o llavero al RC522.");
}

void loop() {
  if (!lector.PICC_IsNewCardPresent() || !lector.PICC_ReadCardSerial()) {
    delay(50);
    return;
  }

  String uid = uidDe(lector.uid);
  bool repetida = uid == ultimoUid && millis() - ultimaLectura < 2500;
  ultimoUid = uid;
  ultimaLectura = millis();
  if (!repetida) validar(uid);

  lector.PICC_HaltA();
  lector.PCD_StopCrypto1();
}
