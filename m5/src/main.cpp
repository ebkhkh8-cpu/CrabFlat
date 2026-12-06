// CrabFlat for M5StickC Plus 2: Clawd, outfits and mini games.
// Buttons: A = front big, B = right side, PWR = left side (short click).
#include <M5Unified.h>
#include <Preferences.h>

#define RGB(r, g, b) ((uint16_t)((((r) & 0xF8) << 8) | (((g) & 0xFC) << 3) | ((b) >> 3)))
static const int W = 240, H = 135;
static M5Canvas cv(&M5.Display);
static Preferences pr;

enum Mode { HOME, WARD, MENU, CK, FL, CL };
static Mode mode = HOME;
static int outfit = 0, cursorAcc = 0, gsel = 0, power = 0, cookies = 0;
static uint32_t acc = 0, hi[3] = {0, 0, 0}, clk = 0;

static const int NOUT = 10, NACC = 8;
static const char* OUTN[NOUT] = {"No suit", "Black suit", "Blue suit", "Grey suit", "Tuxedo",
                                 "Pajama blue", "Pajama pink", "Hoodie", "Hero", "Doctor"};
static const uint16_t OUTC[NOUT] = {0, RGB(33, 33, 33), RGB(26, 42, 94), RGB(107, 112, 120), RGB(13, 13, 13),
                                    RGB(126, 200, 242), RGB(248, 165, 194), RGB(94, 140, 97), RGB(21, 101, 192),
                                    RGB(245, 245, 245)};
static const char* ACCN[NACC] = {"Crown", "Shades", "Top hat", "Propeller", "Headphones", "Flower", "Bow tie", "Halo"};
static const char* GAMES[3] = {"Cookie catch", "Flappy Clawd", "Clicker Clawd"};

static const uint16_t C_BODY = RGB(217, 119, 87), C_DARK = RGB(20, 20, 20), C_WHITE = RGB(255, 255, 255),
                      C_RED = RGB(220, 40, 40), C_YEL = RGB(255, 214, 0);

static void save() {
  pr.putInt("outfit", outfit);
  pr.putUInt("acc", acc);
  pr.putUInt("hi0", hi[0]);
  pr.putUInt("hi1", hi[1]);
  pr.putUInt("hi2", hi[2]);
  pr.putUInt("clk", clk);
  pr.putInt("power", power);
  pr.putInt("cookies", cookies);
}

static void R(int ox, int oy, int c, float bob, float x, float y, float w, float h, uint16_t col) {
  cv.fillRect(ox + (int)(x * c), oy + (int)((y + bob) * c), (int)(w * c) + 1, (int)(h * c) + 1, col);
}

static void drawCrab(int ox, int oy, int c, float bob, bool walk, int ph, bool happy, bool blink) {
  uint32_t t = millis();
  bool dressed = outfit > 0;
  uint16_t oc = OUTC[outfit];
  // legs (clothed to the foot, also while walking)
  const int lx[4] = {3, 5, 9, 11};
  for (int i = 0; i < 4; i++) {
    float len = 2.0f - ((walk && ((i + ph) % 2)) ? 0.7f : 0.0f);
    bool pants = dressed && outfit != 8 ? true : outfit == 8;
    R(ox, oy, c, 0, lx[i], 5, 1, len, pants ? (outfit == 9 ? RGB(55, 71, 79) : oc) : C_BODY);
    if (dressed) R(ox, oy, c, 0, lx[i], 5 + len - 0.4f, 1, 0.4f, C_DARK);
  }
  if (acc & (1 << 7)) {}  // halo drawn later
  // body and arms
  float armL = walk ? (ph ? 0.5f : 0) : 0;
  R(ox, oy, c, bob, 2, 0, 11, 6, C_BODY);
  R(ox, oy, c, bob, 0.2f, 2 + armL, 1.8f, 2, dressed ? oc : C_BODY);
  R(ox, oy, c, bob, 13, 2 + (walk ? 0.5f - armL : 0), 1.8f, 2, dressed ? oc : C_BODY);
  if (dressed) {
    R(ox, oy, c, bob, 2, 4, 11, 2, oc);
    R(ox, oy, c, bob, 2, 2, 1.2f, 2.3f, oc);
    R(ox, oy, c, bob, 11.8f, 2, 1.2f, 2.3f, oc);
  }
  // eyes
  if (happy) {
    for (int e = 0; e < 2; e++) {
      int x = ox + (int)((e ? 10.5f : 4.5f) * c), y = oy + (int)((2.2f + bob) * c);
      cv.drawLine(x - c / 2, y + c / 2, x, y - c / 2, C_DARK);
      cv.drawLine(x, y - c / 2, x + c / 2, y + c / 2, C_DARK);
    }
  } else if (blink) {
    R(ox, oy, c, bob, 4, 2.6f, 1, 0.3f, C_DARK);
    R(ox, oy, c, bob, 10, 2.6f, 1, 0.3f, C_DARK);
  } else {
    R(ox, oy, c, bob, 4, 1.6f, 1, 1.8f, C_DARK);
    R(ox, oy, c, bob, 10, 1.6f, 1, 1.8f, C_DARK);
  }
  // outfit details
  if (outfit >= 1 && outfit <= 4) {
    cv.fillTriangle(ox + (int)(5.6f * c), oy + (int)((4 + bob) * c), ox + (int)(9.4f * c), oy + (int)((4 + bob) * c),
                    ox + (int)(7.5f * c), oy + (int)((6 + bob) * c), C_WHITE);
    if (outfit == 4) {
      cv.fillTriangle(ox + (int)(6.2f * c), oy + (int)((4.2f + bob) * c), ox + (int)(6.2f * c), oy + (int)((5.2f + bob) * c),
                      ox + (int)(7.5f * c), oy + (int)((4.7f + bob) * c), C_RED);
      cv.fillTriangle(ox + (int)(8.8f * c), oy + (int)((4.2f + bob) * c), ox + (int)(8.8f * c), oy + (int)((5.2f + bob) * c),
                      ox + (int)(7.5f * c), oy + (int)((4.7f + bob) * c), C_RED);
    } else {
      R(ox, oy, c, bob, 7.1f, 4.2f, 0.8f, 1.5f, C_RED);
    }
  } else if (outfit == 5 || outfit == 6) {
    for (int i = 0; i < 6; i++) cv.fillCircle(ox + (int)((3 + i * 1.8f) * c), oy + (int)((4.6f + (i % 2) * 0.7f + bob) * c), max(1, c / 6), C_WHITE);
    if (!(acc & ((1 << 0) | (1 << 2)))) {
      cv.fillTriangle(ox + (int)(3.5f * c), oy + (int)((0 + bob) * c), ox + (int)(11.5f * c), oy + (int)((0 + bob) * c),
                      ox + (int)(8 * c), oy + (int)((-2.4f + bob) * c), oc);
      cv.fillCircle(ox + (int)(13 * c), oy + (int)((-0.5f + bob) * c), max(2, c / 3), C_WHITE);
    }
  } else if (outfit == 7) {
    R(ox, oy, c, bob, 5, 5, 5, 1, RGB(60, 90, 62));
  } else if (outfit == 8) {
    R(ox, oy, c, bob, 6.5f, 4.4f, 2, 1.2f, C_YEL);
    R(ox, oy, c, bob, 2, 5.5f, 11, 0.4f, C_RED);
  } else if (outfit == 9) {
    R(ox, oy, c, bob, 10, 4.9f, 1.4f, 0.4f, C_RED);
    R(ox, oy, c, bob, 10.5f, 4.4f, 0.4f, 1.4f, C_RED);
  }
  // accessories
  if (acc & (1 << 0)) {  // crown
    R(ox, oy, c, bob, 4, -1.6f, 7, 1.6f, C_YEL);
    for (int i = 0; i < 3; i++) R(ox, oy, c, bob, 4 + i * 3, -2.4f, 1, 0.9f, C_YEL);
  }
  if (acc & (1 << 1)) R(ox, oy, c, bob, 3, 1.5f, 9, 2, RGB(10, 10, 10));  // shades
  if (acc & (1 << 2)) {                                                   // top hat
    R(ox, oy, c, bob, 3, -0.5f, 9, 0.6f, RGB(20, 20, 20));
    R(ox, oy, c, bob, 4.5f, -3.4f, 6, 3, RGB(20, 20, 20));
    R(ox, oy, c, bob, 4.5f, -1.2f, 6, 0.6f, C_RED);
  }
  if (acc & (1 << 3)) {  // propeller cap
    R(ox, oy, c, bob, 4, -1.2f, 7, 1.2f, RGB(30, 136, 229));
    int hx = ox + (int)(7.5f * c), hy = oy + (int)((-1.6f + bob) * c);
    int len = 2 + (int)(abs(sin(t / 90.0)) * c * 1.8f);
    cv.fillRect(hx - len, hy - 2, len * 2, 3, C_RED);
  }
  if (acc & (1 << 4)) {  // headphones
    R(ox, oy, c, bob, 1.5f, 0.5f, 1.2f, 2.5f, RGB(38, 50, 56));
    R(ox, oy, c, bob, 12.3f, 0.5f, 1.2f, 2.5f, RGB(38, 50, 56));
    R(ox, oy, c, bob, 2, -0.8f, 11, 0.5f, RGB(55, 71, 79));
  }
  if (acc & (1 << 5)) {  // flower
    cv.fillCircle(ox + (int)(11.5f * c), oy + (int)((-0.6f + bob) * c), max(2, c / 2), RGB(236, 64, 122));
    cv.fillCircle(ox + (int)(11.5f * c), oy + (int)((-0.6f + bob) * c), max(1, c / 5), C_YEL);
  }
  if (acc & (1 << 6)) {  // bow tie
    cv.fillTriangle(ox + (int)(6 * c), oy + (int)((4 + bob) * c), ox + (int)(6 * c), oy + (int)((5.2f + bob) * c),
                    ox + (int)(7.5f * c), oy + (int)((4.6f + bob) * c), C_RED);
    cv.fillTriangle(ox + (int)(9 * c), oy + (int)((4 + bob) * c), ox + (int)(9 * c), oy + (int)((5.2f + bob) * c),
                    ox + (int)(7.5f * c), oy + (int)((4.6f + bob) * c), C_RED);
  }
  if (acc & (1 << 7)) {  // halo
    cv.drawEllipse(ox + (int)(7.5f * c), oy + (int)((-2.8f + bob) * c), 3 * c, c / 2, C_YEL);
  }
}

static void text(const char* s, int x, int y, uint16_t col = C_WHITE, int size = 1) {
  cv.setTextColor(col);
  cv.setTextSize(size);
  cv.setCursor(x, y);
  cv.print(s);
}

// ---------------- HOME
static float homeX = 60, homeTarget = 60;
static uint32_t heartT = 0, happyT = 0;

static void homeStep(float dt, uint32_t now) {
  if (M5.BtnA.wasHold() && cookies > 0) {
    cookies--;
    happyT = now;
    save();
  } else if (M5.BtnA.wasClicked()) {
    heartT = now;
    happyT = now;
  }
  if (M5.BtnB.wasClicked()) mode = WARD;
  if (M5.BtnPWR.wasClicked()) mode = MENU;
  bool walk = false;
  if (now > happyT + 1500) {
    if (abs(homeTarget - homeX) < 2) {
      if (random(100) < 2) homeTarget = random(10, W - 100);
    } else {
      homeX += (homeTarget > homeX ? 1 : -1) * 25 * dt;
      walk = true;
    }
  }
  bool happy = now < happyT + 1500;
  float bob = walk ? ((now / 130) % 2 ? -0.3f : 0) : sin(now / 500.0f) * 0.12f;
  cv.fillRect(0, H - 22, W, 22, RGB(40, 30, 26));
  drawCrab((int)homeX, H - 78, 6, bob, walk, (now / 130) % 2, happy, (now % 4000) < 130);
  if (now < heartT + 1200) {
    float k = (now - heartT) / 1200.0f;
    text("<3", (int)homeX + 40, H - 90 - (int)(k * 24), RGB(255, 77, 109), 2);
  }
  text("CrabFlat", 4, 4, C_WHITE, 1);
  char b[24];
  snprintf(b, sizeof b, "cookies %d", cookies);
  text(b, W - 70, 4, C_YEL, 1);
  text("A:pet(hold:feed) B:wardrobe PWR:games", 4, H - 12, RGB(180, 180, 180), 1);
}

// ---------------- WARDROBE
static void wardStep(uint32_t now) {
  if (M5.BtnA.wasClicked()) outfit = (outfit + 1) % NOUT;
  if (M5.BtnB.wasHold()) {
    save();
    mode = HOME;
    return;
  }
  if (M5.BtnB.wasClicked()) cursorAcc = (cursorAcc + 1) % NACC;
  if (M5.BtnPWR.wasClicked()) acc ^= (1u << cursorAcc);
  drawCrab(125, 50, 6, 0, false, 0, false, false);
  char b[40];
  snprintf(b, sizeof b, "Suit: %s", OUTN[outfit]);
  text(b, 4, 4, C_YEL, 1);
  for (int i = 0; i < NACC; i++) {
    snprintf(b, sizeof b, "%c[%c] %s", i == cursorAcc ? '>' : ' ', (acc >> i) & 1 ? 'x' : ' ', ACCN[i]);
    text(b, 4, 20 + i * 11, i == cursorAcc ? C_WHITE : RGB(160, 160, 160), 1);
  }
  text("A:suit B:next PWR:on/off  B hold:back", 4, H - 10, RGB(180, 180, 180), 1);
}

// ---------------- MENU
static void ckReset();
static void flReset();

static void menuStep() {
  if (M5.BtnA.wasClicked()) gsel = (gsel + 1) % 3;
  if (M5.BtnPWR.wasClicked()) {
    mode = HOME;
    return;
  }
  if (M5.BtnB.wasClicked()) {
    if (gsel == 0) {
      ckReset();
      mode = CK;
    } else if (gsel == 1) {
      flReset();
      mode = FL;
    } else {
      mode = CL;
    }
  }
  text("Mini games", 4, 4, C_YEL, 2);
  for (int i = 0; i < 3; i++) {
    char b[40];
    snprintf(b, sizeof b, "%c %s  best %u", i == gsel ? '>' : ' ', GAMES[i], i == 2 ? (unsigned)clk : (unsigned)hi[i]);
    text(b, 8, 40 + i * 20, i == gsel ? C_WHITE : RGB(160, 160, 160), 1);
  }
  text("A:next  B:start  PWR:back", 4, H - 10, RGB(180, 180, 180), 1);
}

// ---------------- COOKIE CATCH
static float ckX;
static struct { float x, y; bool on; } ck[3];
static int ckScore, ckLives;
static bool ckOver;
static uint32_t ckNext;

static void ckReset() {
  ckX = W / 2 - 30;
  ckScore = 0;
  ckLives = 3;
  ckOver = false;
  for (auto& c : ck) c.on = false;
  ckNext = millis() + 500;
}

static void ckStep(float dt, uint32_t now) {
  if (M5.BtnPWR.wasClicked()) {
    save();
    mode = MENU;
    return;
  }
  if (!ckOver) {
    if (M5.BtnA.isPressed()) ckX -= 140 * dt;
    if (M5.BtnB.isPressed()) ckX += 140 * dt;
    ckX = constrain(ckX, 0, W - 60);
    if (now > ckNext) {
      for (auto& c : ck) {
        if (!c.on) {
          c.on = true;
          c.x = random(10, W - 10);
          c.y = -8;
          break;
        }
      }
      ckNext = now + max(350, 900 - ckScore * 15);
    }
    for (auto& c : ck) {
      if (!c.on) continue;
      c.y += (70 + ckScore * 2) * dt;
      if (c.y + 6 >= H - 34 && c.y <= H - 6 && c.x >= ckX - 4 && c.x <= ckX + 64) {
        c.on = false;
        ckScore++;
        cookies++;
      } else if (c.y > H) {
        c.on = false;
        if (--ckLives <= 0) {
          ckOver = true;
          if (ckScore > (int)hi[0]) hi[0] = ckScore;
          save();
        }
      }
    }
  } else if (M5.BtnA.wasClicked()) {
    ckReset();
  }
  for (auto& c : ck) {
    if (!c.on) continue;
    cv.fillCircle((int)c.x, (int)c.y, 6, RGB(160, 100, 50));
    cv.fillCircle((int)c.x - 2, (int)c.y - 1, 1, RGB(60, 30, 10));
    cv.fillCircle((int)c.x + 2, (int)c.y + 2, 1, RGB(60, 30, 10));
  }
  drawCrab((int)ckX, H - 34, 4, 0, false, 0, false, false);
  char b[40];
  snprintf(b, sizeof b, "Score %d  Lives %d", ckScore, ckLives);
  text(b, 4, 4, C_WHITE, 1);
  if (ckOver) text("Game over! A: again", 50, 60, C_YEL, 1);
  else text("A: left  B: right", 4, 16, RGB(160, 160, 160), 1);
}

// ---------------- FLAPPY
static float fy, fvy;
static struct { float x; int gy; bool pass; } pp[3];
static int fScore;
static bool fOver, fRun;

static void flReset() {
  fy = H / 2;
  fvy = 0;
  fScore = 0;
  fOver = false;
  fRun = false;
  for (int i = 0; i < 3; i++) {
    pp[i].x = W + i * 110;
    pp[i].gy = random(40, H - 40);
    pp[i].pass = false;
  }
}

static void flStep(float dt, uint32_t now) {
  if (M5.BtnPWR.wasClicked()) {
    save();
    mode = MENU;
    return;
  }
  if (M5.BtnA.wasPressed()) {
    if (fOver) flReset();
    else {
      fRun = true;
      fvy = -150;
    }
  }
  if (fRun && !fOver) {
    fvy += 420 * dt;
    fy += fvy * dt;
    for (auto& p : pp) {
      p.x -= 70 * dt;
      if (p.x < -24) {
        p.x += 330;
        p.gy = random(40, H - 40);
        p.pass = false;
      }
      if (!p.pass && p.x + 24 < 50) {
        p.pass = true;
        fScore++;
      }
      if (72 > p.x && 28 < p.x + 24 && (fy - 10 < p.gy - 26 || fy + 10 > p.gy + 26)) fOver = true;
    }
    if (fy < 0 || fy > H - 8) fOver = true;
    if (fOver && fScore > (int)hi[1]) {
      hi[1] = fScore;
      save();
    }
  }
  for (auto& p : pp) {
    cv.fillRect((int)p.x, 0, 24, p.gy - 26, RGB(67, 160, 71));
    cv.fillRect((int)p.x, p.gy + 26, 24, H, RGB(67, 160, 71));
  }
  drawCrab(28, (int)fy - 12, 3, 0, fRun && fvy < 0, (now / 100) % 2, fOver, false);
  char b[24];
  snprintf(b, sizeof b, "%d", fScore);
  text(b, W / 2 - 6, 4, C_WHITE, 2);
  if (!fRun || fOver) text(fOver ? "Crash! A: again" : "A: flap", 70, 108, C_YEL, 1);
}

// ---------------- CLICKER
static uint32_t pressT = 0;

static void clStep(uint32_t now) {
  if (M5.BtnPWR.wasClicked()) {
    save();
    mode = MENU;
    return;
  }
  uint32_t cost = (uint32_t)(15 * pow(1.5, power));
  if (M5.BtnA.wasPressed()) {
    clk += 1 + power;
    pressT = now;
    if (clk % 20 == 0) save();
  }
  if (M5.BtnB.wasClicked() && clk >= cost) {
    clk -= cost;
    power++;
    save();
  }
  bool hit = now - pressT < 120;
  drawCrab(W / 2 - (hit ? 50 : 45), 38 - (hit ? 2 : 0), hit ? 7 : 6, hit ? -0.3f : 0, false, 0, hit, false);
  char b[48];
  snprintf(b, sizeof b, "%u", (unsigned)clk);
  text(b, 4, 4, C_YEL, 3);
  snprintf(b, sizeof b, "per click %d   B: upgrade (%u)", 1 + power, (unsigned)cost);
  text(b, 4, H - 22, C_WHITE, 1);
  text("A: click   PWR: back", 4, H - 10, RGB(160, 160, 160), 1);
}

void setup() {
  auto cfg = M5.config();
  M5.begin(cfg);
  M5.Display.setRotation(1);
  cv.setColorDepth(16);
  cv.createSprite(W, H);
  pr.begin("crab", false);
  outfit = constrain(pr.getInt("outfit", 0), 0, NOUT - 1);
  acc = pr.getUInt("acc", 0);
  hi[0] = pr.getUInt("hi0", 0);
  hi[1] = pr.getUInt("hi1", 0);
  hi[2] = pr.getUInt("hi2", 0);
  clk = pr.getUInt("clk", 0);
  power = pr.getInt("power", 0);
  cookies = pr.getInt("cookies", 0);
  randomSeed(micros());
}

void loop() {
  static uint32_t last = 0;
  M5.update();
  uint32_t now = millis();
  float dt = last ? min(0.05f, (now - last) / 1000.0f) : 0;
  last = now;
  cv.fillSprite(mode == HOME || mode == WARD ? RGB(26, 20, 18) : mode == FL ? RGB(126, 200, 242) : RGB(27, 42, 58));
  switch (mode) {
    case HOME: homeStep(dt, now); break;
    case WARD: wardStep(now); break;
    case MENU: menuStep(); break;
    case CK: ckStep(dt, now); break;
    case FL: flStep(dt, now); break;
    case CL: clStep(now); break;
  }
  cv.pushSprite(0, 0);
  delay(16);
}
