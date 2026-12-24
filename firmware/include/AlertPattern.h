#pragma once
#include <stdint.h>

// Schema 1 booleans remain the acknowledged commands, not the current pulse phase.
struct Pins { bool light; bool sound; };

class AlertPattern {
    uint8_t level = 0;
    uint32_t start = 0;
    bool audible = false;
public:
    void update(uint8_t next, bool allowSound, uint32_t now) {
        if (next != level) {
            level = next;
            start = now;
            audible = allowSound && next >= 2;
        }
        if (!allowSound) audible = false;
    }

    Pins sample(uint32_t now) {
        const uint32_t age = now - start;
        if (age >= 450) audible = false;
        const uint32_t halfPeriod = level == 1 ? 500 : 250;
        const bool light = level > 0 && (age / halfPeriod) % 2 == 0;
        const bool second = level == 3 && age >= 300 && age < 450;
        return {light, audible && (age < 150 || second)};
    }
};
