#include <Arduino.h>
#include <WiFi.h>
#include <WebServer.h>
#include <ArduinoJson.h>
#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#if __has_include("secrets.h")
#include "secrets.h"
#else
#define WIFI_SSID "UNCONFIGURED"
#define WIFI_PASSWORD ""
#define DEVICE_KEY "UNCONFIGURED"
#endif

constexpr uint8_t LED_PIN=2, BUZZER_PIN=25;
constexpr uint32_t STATE_TTL_MS=120000;
WebServer server(80);
Adafruit_SSD1306 display(128,64,&Wire,-1);
DynamicJsonDocument state(16384);
bool displayReady=false, led=false, buzzer=false, received=false;
uint32_t lastState=0,lastPage=0,lastWifiRetry=0;
size_t pageIndex=0;
void renderDisplay();

bool authorized() {
    if(strlen(DEVICE_KEY)<16 || String(DEVICE_KEY).startsWith("REPLACE_")) {
        server.send(503,"application/json","{\"error\":\"device_not_configured\"}");return false;
    }
    String candidate=server.header("X-Device-Key");
    if(candidate.length()!=strlen(DEVICE_KEY)) { server.send(401,"application/json","{\"error\":\"unauthorized\"}");return false; }
    uint8_t mismatch=0;for(size_t i=0;i<candidate.length();i++) mismatch|=candidate[i]^DEVICE_KEY[i];
    if(mismatch) { server.send(401,"application/json","{\"error\":\"unauthorized\"}");return false; }
    return true;
}
void outputs(bool nextLed,bool nextBuzzer) {
    led=nextLed;buzzer=nextBuzzer;digitalWrite(LED_PIN,led?HIGH:LOW);digitalWrite(BUZZER_PIN,buzzer?HIGH:LOW);
}
void sendAck(const String& requestId) {
    StaticJsonDocument<256> ack;ack["schemaVersion"]=1;ack["requestId"]=requestId;
    ack["led"]=led;ack["buzzer"]=buzzer;ack["uptimeMs"]=millis();
    String json;serializeJson(ack,json);server.send(200,"application/json",json);
}
void updateState() {
    if(!authorized()) return;
    String body=server.arg("plain");
    if(body.length()>16000) { server.send(413,"application/json","{\"error\":\"too_large\"}");return; }
    DynamicJsonDocument next(16384);
    if(deserializeJson(next,body) || next["schemaVersion"]!=1 || !next["requestId"].is<const char*>() ||
       String(next["requestId"].as<const char*>()).length()>64 || !next["led"].is<bool>() || !next["buzzer"].is<bool>() ||
       !next["debts"].is<JsonArray>() || !next["tasks"].is<JsonArray>() || next["debts"].size()>10 || next["tasks"].size()>10) {
        server.send(400,"application/json","{\"error\":\"invalid_state\"}");return;
    }
    // Full snapshot replaces old customers/tasks, including an empty snapshot after settlement.
    state=next;outputs(state["led"].as<bool>(),state["buzzer"].as<bool>());
    received=true;lastState=millis();renderDisplay();
    sendAck(state["requestId"].as<String>());
}
void renderDisplay() {
    if(!displayReady) return;
    display.clearDisplay();display.setTextSize(1);display.setTextColor(SSD1306_WHITE);display.setCursor(0,0);
    bool fresh=received && (uint32_t)(millis()-lastState)<STATE_TTL_MS;
    display.println(WiFi.status()==WL_CONNECTED?"Wi-Fi OK | So cong no":"MAT WI-FI");
    if(!fresh) { display.println("Cho app dong bo...");display.println("Coi da tat an toan");display.display();return; }
    size_t debts=state["debts"].size(),tasks=state["tasks"].size(),count=debts+tasks;
    if(count==0) { display.println("Khong no den han");display.println("Khong viec AI moi"); }
    else {
        pageIndex%=count;
        if(pageIndex<debts) {
            JsonObject debt=state["debts"][pageIndex];
            display.println(debt["name"].as<String>().substring(0,40));
            char amount[32];snprintf(amount,sizeof(amount),"%llu VND",(unsigned long long)debt["amount"].as<uint64_t>());display.println(amount);
        } else {
            JsonObject task=state["tasks"][pageIndex-debts];display.print("AI: ");
            display.println(task["title"].as<String>().substring(0,30));display.println(task["reason"].as<String>().substring(0,60));
        }
    }
    display.display();
}
void setup() {
    Serial.begin(115200);pinMode(LED_PIN,OUTPUT);pinMode(BUZZER_PIN,OUTPUT);outputs(false,false);
    Wire.begin(21,22);displayReady=display.begin(SSD1306_SWITCHCAPVCC,0x3C);
    WiFi.mode(WIFI_STA);WiFi.setAutoReconnect(true);WiFi.begin(WIFI_SSID,WIFI_PASSWORD);
    const char* headers[]={"X-Device-Key"};server.collectHeaders(headers,1);
    server.on("/state",HTTP_PUT,updateState);
    server.on("/health",HTTP_GET,[](){ if(authorized()) sendAck("health"); });
    server.onNotFound([](){server.send(404,"application/json","{\"error\":\"not_found\"}");});server.begin();
    renderDisplay();Serial.println("DoAn24 ESP32 v6 ready; key is never printed.");
}
void loop() {
    server.handleClient();uint32_t now=millis();
    if(received && (uint32_t)(now-lastState)>=STATE_TTL_MS) { outputs(false,false);received=false;renderDisplay(); }
    if((uint32_t)(now-lastPage)>=5000) { lastPage=now;pageIndex++;renderDisplay(); }
    if(WiFi.status()!=WL_CONNECTED && (uint32_t)(now-lastWifiRetry)>=15000) { lastWifiRetry=now;WiFi.reconnect(); }
    delay(2);
}
