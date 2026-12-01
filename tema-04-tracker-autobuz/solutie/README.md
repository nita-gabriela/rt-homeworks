# Tema 04 – Tracker personal de autobuz pe ESP32-C3

## Descriere și arhitectură

Aplicația Java Swing permite selectarea liniei, direcției și stației de autobuz. Liniile și stațiile sunt preluate prin API REST, iar pozițiile autobuzelor prin RabbitMQ, folosind coada proprie, legată la exchange-ul `cluj.vehicles`.

Java filtrează vehiculele, calculează distanța până la stație și transmite starea prin MQTT către ESP32-C3.

```mermaid
flowchart LR
    C[CTP Cluj live] -->|Poziții GPS| R[RabbitMQ: cluj.vehicles]
    C -->|REST: linii și stații| J[Aplicație Java Swing]
    R --> Q[Coada proprie]
    Q --> J
    J -->|Starea trackerului| M[Broker MQTT]
    M --> E[ESP32-C3]
    E -->|Confirmare BOOT| M
    M --> J
    E --> L[LED]
    B[Buton BOOT] --> E
```

## Mesaje MQTT

Broker: `control.aut.utcluj.ro:11188`.

| Topic | Direcție | Mesaj |
|---|---|---|
| `ssatr/nita-gabriela/tracker/commands` | Java → ESP32 | `sessionId\|state` |
| `ssatr/nita-gabriela/tracker/boot` | ESP32 → Java | `sessionId` |

Java transmite starea la aproximativ 2 secunde. Identificatorul sesiunii permite asocierea confirmării BOOT cu monitorizarea curentă.

## Taskuri FreeRTOS

- **Comunicație MQTT:** recepționează starea și transmite confirmarea.
- **Control LED:** modifică semnalizarea în funcție de starea primită.
- **Tratarea butonului:** procesează evenimentul generat de apăsarea BOOT.

Butonul BOOT este tratat printr-o întrerupere ISR, iar publicarea MQTT se realizează în context de task.

Pentru comunicație se reutilizează `connection.h` și `connection.cpp` din temele anterioare.

## LED și buton

| Distanță / stare | LED |
|---|---|
| Peste 1000 m | Clipește lent |
| Între 300 și 1000 m | Clipește rapid |
| Sub 300 m | Aprins continuu |
| Lipsă date sau urcare confirmată | Stins |

Butonul BOOT confirmă urcarea în autobuz. Confirmarea ajunge prin MQTT la Java, iar monitorizarea se încheie.

Urcarea poate fi confirmată și din interfața grafică atunci când autobuzul este aproape.

## Rulare

1. Se deschide proiectul `aplicatie-java` în IntelliJ IDEA, cu Java 17+ și Maven.
2. Se configurează local `Secrets.java` cu cheia API și datele RabbitMQ.
3. Se deschide schița `esp32_tracker` în Arduino IDE și se configurează Wi-Fi și MQTT.
4. Se selectează placa ESP32-C3 și portul serial, apoi se încarcă programul.
5. Se rulează clasa `Main` din Java și se selectează linia, direcția și stația.
6. Se urmărește LED-ul și se apasă BOOT pentru confirmarea urcării