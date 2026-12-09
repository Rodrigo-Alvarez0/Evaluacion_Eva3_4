#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <Servo.h>
#include <Adafruit_NeoPixel.h>

// RC522: SDA D2, SCK D5, MOSI D7, MISO D6, RST D1, 3.3V 3V, GND GND
// Microservo: señal D8, rojo VU, marron GND
// CJMCU-2812-V12: DI D3, 5V VU, GND GND. DO sin cable.

const char* ssid = "J3tbl4k";
const char* password = "qwerty123";
const char* API_URL = "http://18.213.117.245/acceso.php";

MFRC522 lector(D2, D1);
Servo barrera;
Adafruit_NeoPixel aro(12, D3, NEO_GRB + NEO_KHZ800);

const int ABIERTA = 90;
const int CERRADA = 0;
int posicionServo = CERRADA;
unsigned long cerrarEn = 0;
unsigned long rojoHasta = 0;
unsigned long proximoComando = 0;
String ultimoUid = "";
unsigned long ultimaLectura = 0;

void pintar(uint32_t color) {
  if (barrera.attached()) barrera.detach();
  for (int i = 0; i < 12; i++) aro.setPixelColor(i, color);
  aro.show();
  barrera.attach(D8, 500, 2400);
  barrera.write(posicionServo);
}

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

String campo(const String& json, const char* nombre) {
  String clave = String("\"") + nombre + "\":\"";
  int inicio = json.indexOf(clave);
  if (inicio < 0) return "";
  inicio += clave.length();
  int fin = json.indexOf('"', inicio);
  if (fin < 0) return "";
  return json.substring(inicio, fin);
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

void reportar(const char* estado) {
  postForm(String("accion=reportar_estado&estado=") + estado);
}

void abrir(bool cerrarSolo) {
  posicionServo = ABIERTA;
  rojoHasta = 0;
  pintar(aro.Color(0, 80, 0));
  cerrarEn = cerrarSolo ? millis() + 10000 : 0;
  reportar("ABIERTA");
}

void cerrarBarrera() {
  posicionServo = CERRADA;
  cerrarEn = 0;
  pintar(aro.Color(0, 0, 0));
  reportar("CERRADA");
}

void denegar() {
  pintar(aro.Color(80, 0, 0));
  rojoHasta = millis() + 3000;
}

void validar(const String& uid) {
  Serial.println("Tarjeta: " + uid);
  String respuesta = postForm("accion=validar_rfid&codigo=" + uid);
  if (respuesta.length() == 0) {
    Serial.println("Sin respuesta de AWS");
    denegar();
    return;
  }
  String resultado = campo(respuesta, "resultado");
  if (resultado == "PERMITIDO") {
    Serial.println("Acceso valido");
    abrir(true);
  } else {
    Serial.println("Acceso fallido");
    denegar();
  }
}

void atenderComando() {
  if (millis() < proximoComando) return;
  proximoComando = millis() + 700;
  String respuesta = postForm("accion=comando_pendiente");
  String comando = campo(respuesta, "comando");
  if (comando.length() == 0) return;
  if (comando == "ABRIR") abrir(false);
  else if (comando == "CERRAR") cerrarBarrera();
  else if (comando == "PERMITIR") abrir(true);
  else if (comando == "DENEGAR") denegar();
}

void setup() {
  Serial.begin(115200);
  SPI.begin();
  lector.PCD_Init();
  aro.begin();
  aro.setBrightness(40);
  aro.show();
  barrera.attach(D8, 500, 2400);
  barrera.write(CERRADA);

  WiFi.mode(WIFI_STA);
  WiFi.begin(ssid, password);
  Serial.print("Conectando a ");
  Serial.println(ssid);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println();
  Serial.print("WiFi conectado. IP ");
  Serial.println(WiFi.localIP());
  Serial.println("Acerca una tarjeta o llavero");
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    WiFi.reconnect();
    delay(500);
    return;
  }

  if (cerrarEn != 0 && millis() >= cerrarEn) cerrarBarrera();
  if (rojoHasta != 0 && millis() >= rojoHasta && posicionServo == CERRADA) {
    rojoHasta = 0;
    pintar(aro.Color(0, 0, 0));
  }

  if (lector.PICC_IsNewCardPresent() && lector.PICC_ReadCardSerial()) {
    String uid = uidDe(lector.uid);
    bool repetida = uid == ultimoUid && millis() - ultimaLectura < 2500;
    ultimoUid = uid;
    ultimaLectura = millis();
    lector.PICC_HaltA();
    lector.PCD_StopCrypto1();
    if (!repetida) validar(uid);
  }

  atenderComando();
}
