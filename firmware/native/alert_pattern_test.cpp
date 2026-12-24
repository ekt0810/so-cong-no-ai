#include "../include/AlertPattern.h"
#define VERIFY(expr) do { if (!(expr)) return __LINE__; } while (false)
int main() {
    AlertPattern p;
    VERIFY(!p.sample(0).light && !p.sample(0).sound);
    p.update(1, true, 0);
    VERIFY(p.sample(0).light && !p.sample(0).sound);
    VERIFY(p.sample(499).light && !p.sample(500).light && p.sample(1000).light);
    p.update(2, true, 2000);
    VERIFY(p.sample(2000).sound && !p.sample(2150).sound);
    VERIFY(!p.sample(2250).light && !p.sample(2300).sound);
    p.update(3, true, 3000);
    VERIFY(p.sample(3000).sound && !p.sample(3150).sound && p.sample(3300).sound);
    VERIFY(!p.sample(3450).sound);
    p.update(3, true, 8000);
    VERIFY(!p.sample(8000).sound);
    p.update(2, false, 9000);
    VERIFY(p.sample(9000).light && !p.sample(9000).sound);
    p.update(2, true, 9050);
    VERIFY(!p.sample(9050).sound);
    p.update(3, true, 10000);
    p.update(3, false, 10010);
    VERIFY(!p.sample(10010).sound && !p.sample(10300).sound);
    p.update(0, false, 10020);
    VERIFY(!p.sample(10020).light && !p.sample(10020).sound);
    p.update(3, true, UINT32_MAX - 50);
    VERIFY(p.sample(0).sound && !p.sample(200).sound && p.sample(300).sound);
    return 0;
}
