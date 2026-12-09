/*
 * Control de acceso para la placa de la foto: NodeMCU Base v1.0 (ESP-12, ESP8266).
 * En Arduino IDE elige la placa "NodeMCU 1.0 (ESP-12E Module)".
 * Paquete de placas: esp8266 de ESP8266 Community. No uses el paquete ESP32.
 *
 * Librerías:
 *   - MFRC522
 *   - Adafruit NeoPixel
 *   - ArduinoJson 6
 *   Servo.h viene con el núcleo ESP8266.
 *
 * RC522 a 3,3 V (pin 3V de la base). No lo alimentes con 5 V. IRQ no se conecta.
 *   SDA  -> D2
 *   SCK  -> D5
 *   MOSI -> D7
 *   MISO -> D6
 *   RST  -> D1
 *   GND  -> GND
 *   3.3V -> 3V
 * Aro de 12 LEDs: DIN -> D4, 5 V y GND común.
 * Servo: señal -> D8, 5 V externo y GND común. 0° cerrada, 90° abierta.
 * Si la placa no arranca al flashear, desconecta el servo y el aro, carga el programa y vuelve a conectarlos.
 */

#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <Servo.h>
#include <Adafruit_NeoPixel.h>
#include <ArduinoJson.h>

const char* WIFI_SSID = "J3tbl4k";
const char* WIFI_PASS = "qwerty123";
const char* API_URL = "http://18.213.117.245/acceso.php";

#define SS_PIN D2
#define RST_PIN D1
#define SERVO_PIN D8
#define LED_PIN D4
#define LED_COUNT 12
#define ABIERTA 90
#define CERRADA 0

MFRC522 rfid(SS_PIN, RST_PIN);
Servo barrera;
Adafruit_NeoPixel aro(LED_COUNT, LED_PIN, NEO_GRB + NEO_KHZ800);

bool barreraAbierta = false;
unsigned long cerrarEn = 0;
unsigned long ledsHasta = 0;
String ultimoUid = "";
unsigned long ultimoLectura = 0;

void pintar(uint32_t color) {
  for (int i = 0; i < LED_COUNT; i++) aro.setPixelColor(i, color);
  aro.show();
}

void apagarLeds() {
  pintar(aro.Color(0, 0, 0));
}

String postForm(const String& cuerpo) {
  if (WiFi.status() != WL_CONNECTED) return "";
  WiFiClient cliente;
  HTTPClient http;
  http.setTimeout(4000);
  if (!http.begin(cliente, API_URL)) return "";
  http.addHeader("Content-Type", "application/x-www-form-urlencoded");
  int status = http.POST(cuerpo);
  String respuesta = status > 0 ? http.getString() : "";
  http.end();
  return respuesta;
}

void reportar(const char* estado) {
  postForm(String("accion=reportar_estado&estado=") + estado);
}

void abrir(bool cerrarSolo) {
  barrera.write(ABIERTA);
  barreraAbierta = true;
  pintar(aro.Color(0, 80, 0));
  ledsHasta = 0;
  cerrarEn = cerrarSolo ? millis() + 10000 : 0;
  reportar("ABIERTA");
}

void cerrar() {
  barrera.write(CERRADA);
  barreraAbierta = false;
  cerrarEn = 0;
  apagarLeds();
  reportar("CERRADA");
}

void denegar() {
  pintar(aro.Color(80, 0, 0));
  ledsHasta = millis() + 3000;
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

void validar(String uid) {
  String respuesta = postForm("accion=validar_rfid&codigo=" + uid);
  StaticJsonDocument<512> doc;
  if (deserializeJson(doc, respuesta)) {
    denegar();
    return;
  }
  const char* resultado = doc["resultado"] | "";
  if (strcmp(resultado, "PERMITIDO") == 0) abrir(true);
  else denegar();
}

void atenderComando() {
  String respuesta = postForm("accion=comando_pendiente");
  StaticJsonDocument<256> doc;
  if (deserializeJson(doc, respuesta)) return;
  const char* comando = doc["comando"] | "";
  if (strlen(comando) == 0) return;
  if (strcmp(comando, "ABRIR") == 0) abrir(false);
  else if (strcmp(comando, "CERRAR") == 0) cerrar();
  else if (strcmp(comando, "PERMITIR") == 0) abrir(true);
  else if (strcmp(comando, "DENEGAR") == 0) denegar();
}

void setup() {
  Serial.begin(115200);
  SPI.begin();
  rfid.PCD_Init();
  aro.begin();
  aro.setBrightness(40);
  apagarLeds();
  barrera.attach(SERVO_PIN);
  barrera.write(CERRADA);

  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  Serial.print("Conectando WiFi");
  for (int i = 0; i < 40 && WiFi.status() != WL_CONNECTED; i++) {
    delay(250);
    Serial.print(".");
  }
  Serial.println(WiFi.status() == WL_CONNECTED ? " listo" : " sin red");
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    WiFi.reconnect();
    delay(500);
    return;
  }

  if (cerrarEn != 0 && millis() >= cerrarEn) cerrar();
  if (ledsHasta != 0 && millis() >= ledsHasta) {
    ledsHasta = 0;
    if (!barreraAbierta) apagarLeds();
  }

  if (rfid.PICC_IsNewCardPresent() && rfid.PICC_ReadCardSerial()) {
    String uid = uidDe(rfid.uid);
    bool repetida = uid == ultimoUid && millis() - ultimoLectura < 2500;
    ultimoUid = uid;
    ultimoLectura = millis();
    if (!repetida) {
      Serial.println(uid);
      validar(uid);
    }
    rfid.PICC_HaltA();
    rfid.PCD_StopCrypto1();
  }

  atenderComando();
  delay(350);
}
