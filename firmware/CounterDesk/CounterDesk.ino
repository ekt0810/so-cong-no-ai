#include <WiFi.h>
#include <Wire.h>
#include <Preferences.h>
#include <Adafruit_SSD1306.h>
#include <mbedtls/gcm.h>
#include <esp_random.h>

// Optional: use the store's 2.4 GHz Wi-Fi. Blank creates a private access point.
const char* STORE_SSID = "";
const char* STORE_PASSWORD = "";
constexpr int RED_LED = 25, AMBER_LED = 26, BUZZER = 27;
constexpr uint32_t LEASE_MS = 18000;
WiFiServer server(8424);
Adafruit_SSD1306 display(128, 64, &Wire, -1);
uint8_t keyBytes[16];
bool haveState = false, sound = false, oledReady = false;
uint32_t lastUpdate = 0;
String priorScreen;

String hexOf(const uint8_t* data, size_t n) {
  static const char digits[] = "0123456789abcdef";
  String hex;
  hex.reserve(n * 2);
  for (size_t i = 0; i < n; i++) {
    hex += digits[data[i] >> 4]; hex += digits[data[i] & 15];
  }
  return hex;
}

bool unhex(const String& hex, uint8_t* dst, size_t capacity) {
  if (hex.length() % 2 || hex.length() > capacity * 2) return false;
  for (size_t i = 0; i < hex.length(); i++) {
    char c = hex[i];
    int v = (c >= '0' && c <= '9') ? c - '0' : (c >= 'a' && c <= 'f') ? c - 'a' + 10 : -1;
    if (v < 0) return false;
    if (i % 2 == 0) dst[i / 2] = v << 4; else dst[i / 2] |= v;
  }
  return true;
}

void paint(const String& text) {
  if (!oledReady || priorScreen == text) return;
  priorScreen = text;
  display.clearDisplay();
  display.setCursor(0, 0);
  display.print(text);
  display.display();
}

void tick() {
  if (haveState && millis() - lastUpdate >= LEASE_MS) {
    haveState = false;
    sound = false;
    digitalWrite(RED_LED, LOW);
    digitalWrite(AMBER_LED, LOW);
    paint("SO CONG NO\n\nCho ung dung dong bo");
  }
  digitalWrite(BUZZER, haveState && sound && millis() % 3500 < 140 ? HIGH : LOW);
}

bool applyPacket(WiFiClient& client, const String& challenge, const String& hex) {
  uint8_t packet[240], plain[240] = {};
  size_t size = hex.length() / 2;
  if (size <= 28 || !unhex(hex, packet, sizeof(packet))) return false;
  size_t len = size - 28;
  mbedtls_gcm_context gcm;
  mbedtls_gcm_init(&gcm);
  int rc = mbedtls_gcm_setkey(&gcm, MBEDTLS_CIPHER_ID_AES, keyBytes, 128);
  if (!rc) rc = mbedtls_gcm_auth_decrypt(&gcm, len, packet, 12, nullptr, 0,
                                          packet + 12 + len, 16, packet + 12, plain);
  if (rc) { mbedtls_gcm_free(&gcm); return false; }
  String text((char*)plain);
  String prefix = "SET|" + challenge + "|";
  int led, beep, count, consumed = 0;
  unsigned long long balance;
  char name[43] = {};
  if (!text.startsWith(prefix) || sscanf(text.c_str() + prefix.length(), "%d|%d|%d|%llu|%42[^|]%n",
       &led, &beep, &count, &balance, name, &consumed) != 5 ||
       prefix.length() + consumed != text.length() || led < 0 || led > 2 ||
       beep < 0 || beep > 1 || count < 0 || (led == 0) != (count == 0) ||
       (led == 0 && (balance != 0 || beep))) {
    mbedtls_gcm_free(&gcm); return false;
  }
  digitalWrite(RED_LED, led == 2);
  digitalWrite(AMBER_LED, led == 1);
  haveState = true;
  sound = beep;
  lastUpdate = millis();
  char screen[160];
  if (count) snprintf(screen, sizeof(screen), "%s\n\n%s\n%llu VND\n\nCho xu ly: %d don",
                      led == 2 ? "QUA HAN" : "DEN HAN HOM NAY", name, balance, count);
  else snprintf(screen, sizeof(screen), "SO CONG NO\n\nDa xu ly het");
  paint(screen);
  tick();
  const String ack = "ACK|" + challenge + "|" + hexOf(packet, 12);
  uint8_t response[128];
  esp_fill_random(response, 12);
  rc = mbedtls_gcm_crypt_and_tag(&gcm, MBEDTLS_GCM_ENCRYPT, ack.length(), response, 12, nullptr, 0,
       (const uint8_t*)ack.c_str(), response + 12, 16, response + 12 + ack.length());
  mbedtls_gcm_free(&gcm);
  if (!rc) { client.print(hexOf(response, 28 + ack.length())); client.write('\n'); }
  return !rc;
}

void setup() {
  Serial.begin(115200);
  pinMode(RED_LED, OUTPUT); pinMode(AMBER_LED, OUTPUT); pinMode(BUZZER, OUTPUT);
  Wire.begin(21, 22);
  oledReady = display.begin(SSD1306_SWITCHCAPVCC, 0x3C);
  if (oledReady) { display.setTextSize(1); display.setTextColor(SSD1306_WHITE); }
  WiFi.mode(*STORE_SSID ? WIFI_STA : WIFI_AP);
  Preferences prefs;
  prefs.begin("debt-counter", false);
  if (prefs.getBytesLength("pair") != sizeof(keyBytes)) {
    esp_fill_random(keyBytes, sizeof(keyBytes));
    prefs.putBytes("pair", keyBytes, sizeof(keyBytes));
  } else prefs.getBytes("pair", keyBytes, sizeof(keyBytes));
  String wifiPassword = prefs.getString("apPass", "");
  if (!wifiPassword.length()) {
    uint8_t secret[8]; esp_fill_random(secret, 8);
    wifiPassword = hexOf(secret, 8); prefs.putString("apPass", wifiPassword);
  }
  prefs.end();
  Serial.println("Pair code: " + hexOf(keyBytes, sizeof(keyBytes)));
  if (*STORE_SSID) {
    WiFi.setAutoReconnect(true); WiFi.begin(STORE_SSID, STORE_PASSWORD);
    while (WiFi.status() != WL_CONNECTED) { paint("Dang noi Wi-Fi..."); delay(200); }
  } else {
    const String ssid = "SoCongNo-" + WiFi.softAPmacAddress().substring(12);
    WiFi.softAP(ssid.c_str(), wifiPassword.c_str());
    Serial.println("Wi-Fi: " + ssid + " / " + wifiPassword);
  }
  const String ip = (*STORE_SSID ? WiFi.localIP() : WiFi.softAPIP()).toString();
  Serial.println("IP: " + ip);
  paint("SO CONG NO\n\nIP: " + ip + "\nCho ung dung dong bo");
  server.begin();
}

void loop() {
  tick();
  WiFiClient client = server.accept();
  if (!client) { delay(4); return; }
  uint8_t nonce[16]; esp_fill_random(nonce, 16);
  const String challenge = hexOf(nonce, 16);
  client.print(challenge); client.write('\n');
  String line;
  uint32_t start = millis();
  while (client.connected() && millis() - start < 2200 && line.length() < 480) {
    tick();
    if (!client.available()) { delay(2); continue; }
    int ch = client.read();
    if (ch == '\n') { applyPacket(client, challenge, line); break; }
    if (ch < 32 || ch > 126) break;
    line += (char)ch;
  }
  client.stop();
}
