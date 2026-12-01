#include "connection.h"
#include "config.h"

constexpr int LED=8, BOOT=9; 
struct Command { char text[COMMAND_MAX_LEN]; };
QueueHandle_t commandQueue;
QueueHandle_t ledQueue, bootQueue;
TaskHandle_t buttonTask;
enum State { NO_DATA, FAR, MEDIUM, NEAR, BOARDED };
char session[40]={}; 
bool pending=false;
unsigned long lastStatus=0;
void IRAM_ATTR onBoot(){BaseType_t wake=pdFALSE;vTaskNotifyGiveFromISR(buttonTask,&wake);if(wake)portYIELD_FROM_ISR();}
void setState(State s){xQueueOverwrite(ledQueue,&s);}
void command_received(const char* text){
  Command c{}; snprintf(c.text,sizeof(c.text),"%s",text);
  xQueueOverwrite(commandQueue,&c);
}
void receive(char* buf){
  char* sep=strchr(buf,'|');if(!sep)return;*sep++=0;
  if(strlen(buf)!=36)return;
  if(strcmp(session,buf)){strcpy(session,buf);pending=false;}
  State s=NO_DATA;
  if(!strcmp(sep,"FAR"))s=FAR;else if(!strcmp(sep,"MEDIUM"))s=MEDIUM;else if(!strcmp(sep,"NEAR"))s=NEAR;else if(!strcmp(sep,"BOARDED")){s=BOARDED;pending=false;}
  lastStatus=millis();setState(s);
}
void taskMQTT(void*){
  for(;;){
    Command c;
    if(xQueueReceive(commandQueue,&c,0)==pdTRUE)receive(c.text);
    bool active=session[0]&&millis()-lastStatus<10000;
    if(!active)setState(NO_DATA);
    bool pressed;
    if(xQueueReceive(bootQueue,&pressed,0)==pdTRUE && active)pending=true;
    if(pending&&active){static unsigned long sent=0;if(millis()-sent>=1000){mqtt_publish("boot",session);sent=millis();}}
    vTaskDelay(pdMS_TO_TICKS(20));
  }
}
void taskLED(void*){
  State s=NO_DATA,next;unsigned long start=millis();
  TickType_t tick=xTaskGetTickCount();
  for(;;){
    if(xQueueReceive(ledQueue,&next,0)==pdTRUE && next!=s){s=next;start=millis();}
    unsigned long elapsed=millis()-start;
    bool on=s==NEAR||(s==FAR&&elapsed%1000<500)||(s==MEDIUM&&elapsed%250<125);
    digitalWrite(LED,on?LOW:HIGH);
    vTaskDelayUntil(&tick,pdMS_TO_TICKS(25));
  }
}
void taskButton(void*){
  for(;;){ulTaskNotifyTake(pdTRUE,portMAX_DELAY);vTaskDelay(pdMS_TO_TICKS(40));
    if(digitalRead(BOOT)==LOW){bool pressed=true;xQueueOverwrite(bootQueue,&pressed);while(digitalRead(BOOT)==LOW)vTaskDelay(pdMS_TO_TICKS(20));}
    ulTaskNotifyTake(pdTRUE,0);
  }
}
void setup(){
  Serial.begin(115200);
  pinMode(LED,OUTPUT);digitalWrite(LED,HIGH);pinMode(BOOT,INPUT_PULLUP);
  ledQueue=xQueueCreate(1,sizeof(State));bootQueue=xQueueCreate(1,sizeof(bool));
  commandQueue=xQueueCreate(1,sizeof(Command));
  if(!commandQueue || !ledQueue || !bootQueue){Serial.println("Eroare cozi");return;}
  wifi_connect();
  time_sync();
  mqtt_start();
  xTaskCreate(taskLED,"LED",2048,nullptr,2,nullptr);
  xTaskCreate(taskButton,"BOOT",2048,nullptr,3,&buttonTask);
  xTaskCreate(taskMQTT,"MQTT",8192,nullptr,1,nullptr);
  attachInterrupt(digitalPinToInterrupt(BOOT),onBoot,FALLING);
}
void loop(){vTaskDelay(pdMS_TO_TICKS(1000));}
