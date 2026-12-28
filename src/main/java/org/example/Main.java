package org.example;

import processing.core.PApplet;
import processing.core.PImage;

import javax.sound.sampled.*;
import java.util.ArrayList;

public class Main extends PApplet {

    private PImage bgImg;

    float vinylAngle = 0;
    float spinSpeed = 0.03f;
    float prevMouseAngle = 0;
    boolean isScratching = false;
    boolean frenchExitTheme = false;

    boolean tonearmOnRecord = true;
    boolean draggingTonearm = false;
    float tonearmAngle = 0.42f;
    volatile float needleDropCrackle = 0f;

    boolean polaroidFlipped = false;
    float polaroidFlipAnim = 1.0f;

    volatile boolean lofiFilterOn = true;
    volatile boolean heavyCrackleOn = false;
    volatile boolean beatGrooveOn = true;

    volatile float[] audioWaveform = new float[48];
    volatile double sharedPhase = 0;


    Superstar activeSuperstar = null;
    int lastSuperstarTime = 0;
    final int SUPERSTAR_INTERVAL_MS = 30000;
    boolean blackoutMode = false;
    float patternFade = 0f;
    float smoothEnergy = 0f;
    ArrayList<PatternPulse> patternPulses = new ArrayList<>();

    final float RETURN_STAR_X = 758;
    final float RETURN_STAR_Y = 42;

    int currentTrack = 0;
    String[] trackNames = {
            "01. LOVERS ROCK",
            "02. CIGARETTES OUT THE WINDOW",
            "03. BLUE HAIR"
    };

    String[] trackChords = {
            "Fmaj7  •  Em7  •  Dm7  •  Cmaj7",
            "Am7  •  Dm7  •  G7  •  Cmaj7",
            "Ebmaj7  •  Cm7  •  Fm7  •  Bb7"
    };

    String[] trackMeta = {
            "WHO REALLY CARES (2016) • 33 RPM",
            "WHO REALLY CARES (2016) • SIDE A",
            "DEATH OF A PARTY GIRL (2018) • LP"
    };

    String[][] trackLyrics = {
            {"Lovers rock", "Because love can burn like a cigarette", "Who really cares?", "Taking what's not yours"},
            {"Cigarettes out the window", "She only smokes when she's bored", "Not allowed", "It almost worked"},
            {"Blue hair", "Cut it off just to see how it feels", "Birds don't sing", "Louise"}
    };

    ArrayList<Ripple> ripples = new ArrayList<>();
    ArrayList<FallingStarStrand> starStrands = new ArrayList<>();
    ArrayList<ShootingStar> shootingStars = new ArrayList<>();
    ArrayList<Sparkle> sparkles = new ArrayList<>();

    volatile float currentPlaybackRate = 1.0f;
    volatile int activeTrackIndex = 0;
    volatile boolean running = true;

    public static void main(String[] args) {
        PApplet.main(Main.class.getName());
    }

    @Override
    public void settings() {
        size(800, 600);
    }

    @Override
    public void setup() {
        bgImg = loadImage("src/main/java/org/example/tvgirl.jpeg");
        bgImg.resize(width, height);

        for (int i = 0; i < 40; i++) {
            starStrands.add(new FallingStarStrand(
                    random(20, width - 20),
                    random(-height, height),
                    random(6, 13),
                    i % 2 == 0
            ));
        }
        spawnShootingStar();
        lastSuperstarTime = millis();
        startRetroAudioEngine();
    }

    @Override
    public void draw() {
        if (blackoutMode) {
            drawBlackoutPatterns();
            return;
        }

        int bgCol = frenchExitTheme ? color(28, 6, 18) : color(18, 4, 40);
        int primaryCol = frenchExitTheme ? color(255, 51, 85) : color(255, 77, 141);
        int secondaryCol = frenchExitTheme ? color(255, 214, 224) : color(0, 229, 255);

        image(bgImg, 0, 0, width, height);

        float cx = width / 2f + 75;
        float cy = height / 2f + 5;
        float pivotX = cx + 195;
        float pivotY = cy - 125;

        if (frameCount % 260 == 0) {
            spawnShootingStar();
        }
        for (int i = shootingStars.size() - 1; i >= 0; i--) {
            ShootingStar ss = shootingStars.get(i);
            ss.x += ss.vx;
            ss.y += ss.vy;
            ss.alpha -= 4.5f;

            strokeWeight(2);
            for (int t = 0; t < 12; t++) {
                float ratio = t / 12f;
                stroke(lerpColor(secondaryCol, color(255), 1 - ratio), ss.alpha * (1 - ratio));
                line(ss.x - ss.vx * t * 0.6f, ss.y - ss.vy * t * 0.6f,
                        ss.x - ss.vx * (t + 1) * 0.6f, ss.y - ss.vy * (t + 1) * 0.6f);
            }
            drawFourPointStar(ss.x, ss.y, 6, color(255), ss.alpha);
            if (ss.alpha <= 0) shootingStars.remove(i);
        }

        float windSway = (spinSpeed - 0.03f) * 45f;
        boolean mouseInSky = dist(mouseX, mouseY, cx, cy) > 165 && mouseX > 245;

        for (FallingStarStrand s : starStrands) {
            s.y += s.fallSpeed + abs(spinSpeed) * 12f;
            float swayX = s.x + sin(frameCount * 0.025f + s.phase) * 8f + windSway;

            if (s.y - s.threadLength > height + 20) {
                s.y = -20;
                s.x = random(20, width - 20);
            }

            int col = s.isPink ? primaryCol : secondaryCol;
            float twinkle = sin(frameCount * 0.09f + s.phase) * 0.3f + 0.85f;

            if (mouseInSky) {
                float dMouse = dist(mouseX, mouseY, swayX, s.y);
                if (dMouse < 130) {
                    float lineAlpha = map(dMouse, 0, 130, 140, 0);
                    stroke(secondaryCol, lineAlpha);
                    strokeWeight(1.1f);
                    line(mouseX, mouseY, swayX, s.y);
                }
            }

            for (float dy = 0; dy < s.threadLength; dy += 8) {
                float threadAlpha = map(dy, 0, s.threadLength, 150, 0);
                stroke(col, threadAlpha);
                strokeWeight(1.2f);
                line(swayX, s.y - dy, swayX, s.y - dy - 4);
            }

            noFill();
            stroke(col, 180);
            strokeWeight(1.2f);
            circle(swayX, s.y - s.threadLength * 0.45f, 5);

            noStroke();
            fill(255, 255, 255, 210 * twinkle);
            circle(swayX + 7, s.y - s.threadLength * 0.22f, 3);

            fill(col, 45 * twinkle);
            circle(swayX, s.y, s.size * 2.6f);

            drawFivePointStar(swayX, s.y, s.size * 0.45f * twinkle, s.size * twinkle, col, 235);
            drawFourPointStar(swayX + s.size * 1.1f, s.y - 5, s.size * 0.45f * twinkle, color(255, 255, 255), 220);
        }

        noFill();
        for (int i = 0; i < 10; i++) {
            float waveY = map(i, 0, 9, 55, height - 55);
            stroke(i % 2 == 0 ? primaryCol : secondaryCol, 38);
            strokeWeight(1.5f);
            beginShape();
            for (int x = 0; x <= width; x += 20) {
                float amp = tonearmOnRecord ? (12 + abs(spinSpeed) * 140) : 4;
                float offset = sin(x * 0.015f + frameCount * 0.04f + i) * amp;
                vertex(x, waveY + offset);
            }
            endShape();
        }

        if (draggingTonearm) {
            float angleToMouse = atan2(mouseY - pivotY, mouseX - pivotX) - HALF_PI + 0.21f;
            tonearmAngle = constrain(angleToMouse, 0.05f, 0.65f);
            boolean wasOn = tonearmOnRecord;
            tonearmOnRecord = tonearmAngle >= 0.34f && tonearmAngle <= 0.64f;
            if (!wasOn && tonearmOnRecord) {
                needleDropCrackle = 1.0f;
                ripples.add(new Ripple(110, 220, "Needle Dropped"));
            }
        } else if (tonearmOnRecord && !isScratching) {
            float grooveProgress = (float) ((sharedPhase % 32.0) / 32.0);
            float targetAngle = lerp(0.38f, 0.58f, grooveProgress);
            tonearmAngle = lerp(tonearmAngle, targetAngle, 0.03f);
        } else if (!tonearmOnRecord) {
            tonearmAngle = lerp(tonearmAngle, 0.14f, 0.08f);
        }

        float dFromCenter = dist(mouseX, mouseY, cx, cy);
        if (mousePressed && !draggingTonearm && dFromCenter < 150) {
            isScratching = true;
            float currentMouseAngle = atan2(mouseY - cy, mouseX - cx);
            float delta = currentMouseAngle - prevMouseAngle;
            if (delta > PI) delta -= TWO_PI;
            if (delta < -PI) delta += TWO_PI;

            spinSpeed = delta;
            prevMouseAngle = currentMouseAngle;

            for (int k = 0; k < 2; k++) {
                sparkles.add(new Sparkle(
                        mouseX + random(-6, 6),
                        mouseY + random(-6, 6),
                        random(-1.8f, 1.8f),
                        random(-2.2f, 0.8f),
                        random(1) > 0.5f ? primaryCol : secondaryCol
                ));
            }

            if (tonearmOnRecord && abs(delta) > 0.07f && frameCount % 8 == 0) {
                String[] currentList = trackLyrics[currentTrack];
                ripples.add(new Ripple(140, 255, currentList[(int) random(currentList.length)]));
            }
        } else {
            isScratching = false;
            float targetSpin = tonearmOnRecord ? 0.03f : 0.004f;
            spinSpeed = lerp(spinSpeed, targetSpin, 0.08f);
        }

        currentPlaybackRate = tonearmOnRecord ? (spinSpeed / 0.03f) : 0.0f;

        noFill();
        strokeWeight(2.5f);
        int bars = audioWaveform.length;
        for (int i = 0; i < bars; i++) {
            float a = map(i, 0, bars, 0, TWO_PI) + vinylAngle * 0.5f;
            float sampleAmp = abs(audioWaveform[i]);
            float pulse = tonearmOnRecord ? (6 + sampleAmp * 115) : 3;
            float r1 = 152;
            float r2 = r1 + pulse;
            stroke(i % 2 == 0 ? secondaryCol : primaryCol, tonearmOnRecord ? 175 : 65);
            line(cx + cos(a) * r1, cy + sin(a) * r1, cx + cos(a) * r2, cy + sin(a) * r2);
        }

        pushMatrix();
        translate(cx, cy);
        vinylAngle += spinSpeed;
        rotate(vinylAngle);

        noStroke();
        fill(primaryCol, 225);
        circle(0, 0, 290);

        stroke(bgCol, 115);
        strokeWeight(1.5f);
        noFill();
        for (int d = 105; d < 275; d += 14) {
            circle(0, 0, d);
        }

        noStroke();
        fill(255, 255, 255, 38);
        arc(0, 0, 285, 285, -0.45f, 0.25f);
        arc(0, 0, 285, 285, PI - 0.45f, PI + 0.25f);

        fill(secondaryCol);
        circle(0, 0, 92);
        fill(bgCol);
        textAlign(CENTER, CENTER);
        textSize(11);
        text(frenchExitTheme ? "FRENCH EXIT" : "TV GIRL", 0, -20);
        textSize(9);
        text("STEREO • 33 RPM", 0, 20);
        circle(0, 0, 14);
        popMatrix();

        float jitter = (tonearmOnRecord && isScratching) ? random(-0.02f, 0.02f) : 0;
        drawTonearm(pivotX, pivotY, tonearmAngle + jitter, secondaryCol, primaryCol);

        drawCassetteWidget(22, 22, bgCol, primaryCol, secondaryCol);
        drawPolaroidSleeve(22, 162, bgCol, primaryCol, secondaryCol);
        drawLofiSwitches(22, 465, bgCol, primaryCol, secondaryCol);

        drawVhsOverlay(width - 24, 24, primaryCol, secondaryCol);

        drawSyncedLyricRibbon(cx, cy + 185, primaryCol, secondaryCol);

        for (int i = sparkles.size() - 1; i >= 0; i--) {
            Sparkle sp = sparkles.get(i);
            sp.x += sp.vx;
            sp.y += sp.vy;
            sp.vy += 0.05f;
            sp.alpha -= 6;
            drawFivePointStar(sp.x, sp.y, sp.size * 0.45f, sp.size, sp.col, sp.alpha);
            if (sp.alpha <= 0) sparkles.remove(i);
        }

        for (int i = ripples.size() - 1; i >= 0; i--) {
            Ripple rip = ripples.get(i);
            noFill();
            stroke(secondaryCol, rip.alpha);
            strokeWeight(2);
            circle(cx, cy, rip.radius);

            noStroke();
            fill(255, 255, 255, rip.alpha);
            textAlign(CENTER);
            textSize(16);
            text(rip.text, cx, cy - rip.radius / 2f - 10);

            rip.radius += 3.2f;
            rip.alpha -= 3.5f;
            if (rip.alpha <= 0) ripples.remove(i);
        }

        if (millis() - lastSuperstarTime >= SUPERSTAR_INTERVAL_MS) {
            spawnSuperstar();
            lastSuperstarTime = millis();
        }
        updateAndDrawSuperstar(secondaryCol);

        stroke(255, 30);
        for (int i = 0; i < 140; i++) {
            point(random(width), random(height));
        }
        stroke(0, 45);
        strokeWeight(1);
        for (int y = 0; y < height; y += 4) {
            line(0, y, width, y);
        }

        fill(255, 190);
        textAlign(CENTER);
        textSize(11);
        text("Drag vinyl to scratch • Drag tonearm to lift/drop needle • Click Polaroid to flip • SPACE for theme", width / 2f + 40, height - 14);
    }


    private void drawBlackoutPatterns() {
        noStroke();
        fill(0, 45);
        rect(0, 0, width, height);

        patternFade = lerp(patternFade, 1.0f, 0.04f);


        float energy = 0;
        for (float s : audioWaveform) {
            energy += abs(s);
        }
        energy = (energy / audioWaveform.length) * 4.5f;
        smoothEnergy = lerp(smoothEnergy, energy, 0.18f);

        if (energy > 0.42f && frameCount % 18 == 0) {
            patternPulses.add(new PatternPulse(width / 2f, height / 2f, random(1) > 0.5f));
        }

        int pink = color(255, 50, 145);
        int cyan = color(0, 240, 255);
        int gold = color(255, 225, 95);

        float centerX = width / 2f + (mouseX - width / 2f) * 0.08f;
        float centerY = height / 2f + (mouseY - height / 2f) * 0.08f;
        float t = frameCount * 0.015f;

        pushMatrix();
        translate(centerX, centerY);

        int numOrbits = 12;
        for (int i = 0; i < numOrbits; i++) {
            float angle = t * (i % 2 == 0 ? 0.7f : -0.5f) + (TWO_PI / numOrbits) * i;
            float orbitRadius = (135 + sin(t * 2.0f + i) * 28 + smoothEnergy * 85) * patternFade;
            float ox = cos(angle) * orbitRadius;
            float oy = sin(angle) * orbitRadius;

            noFill();
            stroke(i % 2 == 0 ? pink : cyan, 120 * patternFade);
            strokeWeight(1.4f);
            circle(ox, oy, 75 + smoothEnergy * 55);


            float nextAngle = t * (i % 2 == 0 ? 0.7f : -0.5f) + (TWO_PI / numOrbits) * ((i + 3) % numOrbits);
            float nx = cos(nextAngle) * orbitRadius;
            float ny = sin(nextAngle) * orbitRadius;
            stroke(lerpColor(pink, cyan, (float) i / numOrbits), 65 * patternFade);
            line(ox, oy, nx, ny);
        }

        noFill();
        for (int layer = 0; layer < 3; layer++) {
            pushMatrix();
            rotate(t * (layer == 1 ? -1.1f : 0.8f) + layer * 0.4f);
            int col = (layer == 0) ? pink : (layer == 1 ? cyan : gold);
            stroke(col, (185 - layer * 35) * patternFade);
            strokeWeight(2.0f - layer * 0.4f);

            beginShape();
            int pts = audioWaveform.length;
            for (int i = 0; i <= pts; i++) {
                int idx = i % pts;
                float a = map(i, 0, pts, 0, TWO_PI);
                float petalWave = sin(a * (6 + layer * 2) + t * 3.0f) * (18 + layer * 8);
                float audioSpike = abs(audioWaveform[idx]) * (140 + layer * 45);
                float r = (65 + layer * 42 + petalWave + audioSpike) * patternFade;
                curveVertex(cos(a) * r, sin(a) * r);
            }
            endShape(CLOSE);
            popMatrix();
        }

        for (int p = 0; p < 4; p++) {
            pushMatrix();
            rotate(t * (p % 2 == 0 ? 1.2f : -1.2f));
            float polyR = (48 + p * 34 + smoothEnergy * 45) * patternFade;
            stroke(p % 2 == 0 ? cyan : pink, 145 * patternFade);
            strokeWeight(1.3f);
            noFill();
            int sides = 6;
            beginShape();
            for (int s = 0; s < sides; s++) {
                float sa = TWO_PI / sides * s;
                vertex(cos(sa) * polyR, sin(sa) * polyR);
            }
            endShape(CLOSE);
            popMatrix();
        }


        float coreScale = (1.0f + smoothEnergy * 0.9f) * patternFade;
        rotate(-t * 1.5f);
        drawFivePointStar(0, 0, 14 * coreScale, 32 * coreScale, gold, 220 * patternFade);
        rotate(t * 3.0f);
        drawFourPointStar(0, 0, 22 * coreScale, color(255), 240 * patternFade);
        popMatrix();

        for (int i = patternPulses.size() - 1; i >= 0; i--) {
            PatternPulse pp = patternPulses.get(i);
            pp.radius += 4.2f;
            pp.alpha -= 3.2f;
            noFill();
            stroke(pp.isPink ? pink : cyan, pp.alpha);
            strokeWeight(2);
            circle(pp.x, pp.y, pp.radius);
            if (pp.alpha <= 0) patternPulses.remove(i);
        }

        for (int i = sparkles.size() - 1; i >= 0; i--) {
            Sparkle sp = sparkles.get(i);
            sp.x += sp.vx;
            sp.y += sp.vy;
            sp.vy += 0.03f;
            sp.alpha -= 5;
            drawFivePointStar(sp.x, sp.y, sp.size * 0.45f, sp.size, sp.col, sp.alpha);
            if (sp.alpha <= 0) sparkles.remove(i);
        }

        stroke(0, 50);
        strokeWeight(1);
        for (int y = 0; y < height; y += 4) {
            line(0, y, width, y);
        }

        drawReturnStarButton(pink, cyan, gold);
    }

    private void drawReturnStarButton(int pink, int cyan, int gold) {
        boolean hovered = dist(mouseX, mouseY, RETURN_STAR_X, RETURN_STAR_Y) < 28;
        float pulse = sin(frameCount * 0.12f) * 3f;
        float scaleFactor = hovered ? 1.22f : 1.0f;

        pushMatrix();
        translate(RETURN_STAR_X, RETURN_STAR_Y);

        noStroke();
        fill(hovered ? pink : gold, hovered ? 75 : 40);
        circle(0, 0, (46 + pulse) * scaleFactor);

        stroke(hovered ? cyan : gold, hovered ? 220 : 120);
        strokeWeight(1.5f);
        fill(0, 180);
        circle(0, 0, 34 * scaleFactor);

        pushMatrix();
        rotate(frameCount * (hovered ? 0.06f : 0.02f));
        drawFivePointStar(0, 0, 6 * scaleFactor, 13 * scaleFactor, hovered ? cyan : gold, 250);
        drawFourPointStar(0, 0, 8 * scaleFactor, color(255), 235);
        popMatrix();

        noStroke();
        fill(255, hovered ? 240 : 145);
        textAlign(CENTER, TOP);
        textSize(9);
        text("VINYL", 0, 22);

        popMatrix();
    }

    private void returnToMainPlayer() {
        blackoutMode = false;
        lastSuperstarTime = millis();
        patternPulses.clear();

        for (int i = 0; i < 24; i++) {
            float a = random(TWO_PI);
            float spd = random(1.5f, 5f);
            int sparkCol = i % 2 == 0 ? color(255, 77, 141) : color(0, 229, 255);
            sparkles.add(new Sparkle(RETURN_STAR_X, RETURN_STAR_Y, cos(a) * spd, sin(a) * spd, sparkCol));
        }
    }

    private void spawnSuperstar() {
        activeSuperstar = new Superstar(random(260, width - 50), -30, random(1.8f, 2.5f));
    }

    private void updateAndDrawSuperstar(int secondaryCol) {
        if (activeSuperstar == null) return;

        activeSuperstar.y += activeSuperstar.fallSpeed;
        activeSuperstar.rotation += 0.04f;
        float swayX = activeSuperstar.x + sin(frameCount * 0.05f) * 22f;
        activeSuperstar.currentX = swayX;

        int goldCol = color(255, 225, 90);
        float pulse = sin(frameCount * 0.15f) * 4f;

        for (int t = 1; t <= 6; t++) {
            float trailY = activeSuperstar.y - t * 12;
            float trailAlpha = map(t, 1, 6, 160, 0);
            drawFourPointStar(swayX, trailY, 10 - t, lerpColor(goldCol, secondaryCol, t / 6f), trailAlpha);
        }

        noStroke();
        fill(255, 225, 90, 65);
        circle(swayX, activeSuperstar.y, 46 + pulse);
        fill(255, 255, 255, 110);
        circle(swayX, activeSuperstar.y, 28 + pulse * 0.5f);

        pushMatrix();
        translate(swayX, activeSuperstar.y);
        rotate(activeSuperstar.rotation);
        drawFivePointStar(0, 0, 10, 22, goldCol, 255);
        drawFourPointStar(0, 0, 14, color(255, 255, 255), 240);
        popMatrix();

        if (activeSuperstar.y > height + 40) {
            activeSuperstar = null;
        }
    }

    private void triggerSuperstarBlackout() {
        blackoutMode = true;
        patternFade = 0f;
        background(0);

        if (activeSuperstar != null) {
            patternPulses.add(new PatternPulse(activeSuperstar.currentX, activeSuperstar.y, true));
            for (int i = 0; i < 40; i++) {
                float a = random(TWO_PI);
                float spd = random(2f, 7f);
                int sparkCol = (i % 3 == 0) ? color(255, 225, 90) : (i % 3 == 1 ? color(255, 45, 135) : color(0, 255, 220));
                sparkles.add(new Sparkle(activeSuperstar.currentX, activeSuperstar.y, cos(a) * spd, sin(a) * spd, sparkCol));
            }
        }

        activeSuperstar = null;
    }

    private void drawPolaroidSleeve(float x, float y, int bgCol, int primaryCol, int secondaryCol) {
        float targetFlip = polaroidFlipped ? -1.0f : 1.0f;
        polaroidFlipAnim = lerp(polaroidFlipAnim, targetFlip, 0.16f);

        pushMatrix();
        translate(x + 105, y + 142);
        rotate(-0.035f);
        scale(abs(polaroidFlipAnim) < 0.05f ? 0.05f : polaroidFlipAnim, 1.0f);

        noStroke();
        fill(0, 95);
        rect(-98, -132, 204, 274, 6);

        fill(246, 240, 244);
        rect(-102, -136, 204, 274, 6);

        if (polaroidFlipAnim >= 0) {
            fill(bgCol);
            rect(-88, -122, 176, 185);

            for (int i = 0; i < 185; i += 4) {
                float t = i / 185f;
                stroke(lerpColor(primaryCol, secondaryCol, t), 160);
                line(-88, -122 + i, 88, -122 + i);
            }

            noStroke();
            if (currentTrack == 0) {
                fill(bgCol, 220);
                circle(-22, -30, 74);
                circle(22, -30, 74);
                fill(255, 240);
                circle(-22, -30, 14);
                circle(22, -30, 14);
            } else if (currentTrack == 1) {
                fill(bgCol, 235);
                rect(-88, -10, 176, 73);
                noFill();
                stroke(255, 210);
                strokeWeight(2);
                for (int w = 0; w < 3; w++) {
                    beginShape();
                    for (int sy = 0; sy < 65; sy += 8) {
                        vertex(-15 + w * 14 + sin(sy * 0.12f + frameCount * 0.05f + w) * 8, -15 - sy);
                    }
                    endShape();
                }
            } else {
                fill(secondaryCol, 230);
                circle(0, -35, 92);
                fill(bgCol);
                circle(-14, -22, 22);
                circle(14, -22, 22);
                stroke(bgCol);
                strokeWeight(4);
                line(-10, -28, 16, -68);
                line(10, -28, -16, -68);
            }

            noStroke();
            fill(30, 15, 35);
            textAlign(CENTER, CENTER);
            textSize(11);
            text(trackNames[currentTrack], 0, 86);
            fill(110, 80, 105);
            textSize(9);
            text(trackMeta[currentTrack], 0, 106);
            text("(click sleeve to flip)", 0, 122);
        } else {
            scale(-1, 1);
            fill(30, 15, 35);
            textAlign(CENTER, CENTER);
            textSize(11);
            text("LINER NOTES & CHORDS", 0, -105);

            stroke(primaryCol);
            strokeWeight(1.5f);
            line(-75, -90, 75, -90);

            noStroke();
            fill(primaryCol);
            textSize(10);
            text(trackChords[currentTrack], 0, -68);

            fill(50, 30, 55);
            textSize(10);
            String[] lyrics = trackLyrics[currentTrack];
            for (int i = 0; i < lyrics.length; i++) {
                text("\"" + lyrics[i] + "\"", 0, -25 + i * 28);
            }

            fill(120, 95, 115);
            textSize(9);
            text("(click to view cover)", 0, 115);
        }

        popMatrix();
    }

    private void drawLofiSwitches(float x, float y, int bgCol, int primaryCol, int secondaryCol) {
        pushMatrix();
        translate(x, y);

        stroke(secondaryCol, 150);
        strokeWeight(1.5f);
        fill(bgCol, 220);
        rect(0, 0, 210, 92, 10);

        noStroke();
        fill(255, 180);
        textAlign(LEFT, CENTER);
        textSize(9);
        text("ANALOG FX RACK", 12, 15);

        String[] labels = {"WARMTH", "CRACKLE", "BEAT"};
        boolean[] states = {lofiFilterOn, heavyCrackleOn, beatGrooveOn};

        for (int i = 0; i < 3; i++) {
            float bx = 12 + i * 64;
            float by = 30;
            boolean active = states[i];

            stroke(active ? secondaryCol : color(255, 70));
            strokeWeight(1.5f);
            fill(active ? primaryCol : color(255, 20));
            rect(bx, by, 58, 48, 6);

            noStroke();
            fill(active ? secondaryCol : color(80, 60, 90));
            circle(bx + 29, by + 14, 8);

            fill(active ? color(255) : color(200, 170));
            textAlign(CENTER, CENTER);
            textSize(9);
            text(labels[i], bx + 29, by + 34);
        }

        popMatrix();
    }

    private void drawVhsOverlay(float rightX, float topY, int primaryCol, int secondaryCol) {
        pushMatrix();
        textAlign(RIGHT, TOP);
        textSize(14);

        boolean blink = (frameCount / 30) % 2 == 0;
        if (tonearmOnRecord) {
            fill(secondaryCol, 220);
            text(blink ? "PLAY  ►" : "PLAY   ", rightX, topY);
        } else {
            fill(primaryCol, 220);
            text("PAUSE ❚❚", rightX, topY);
        }

        int totalSeconds = (int) (sharedPhase * 1.1);
        int mins = (totalSeconds / 60) % 60;
        int secs = totalSeconds % 60;
        int frames = (frameCount * 24 / 60) % 24;

        fill(255, 195);
        textSize(12);
        text(String.format("SP  00:%02d:%02d:%02d", mins, secs, frames), rightX, topY + 20);
        popMatrix();
    }

    private void drawSyncedLyricRibbon(float cx, float y, int primaryCol, int secondaryCol) {
        if (!tonearmOnRecord) return;
        String[] lyrics = trackLyrics[currentTrack];
        double loopPos = (sharedPhase / 2.0) % lyrics.length;
        if (loopPos < 0) loopPos += lyrics.length;

        int lineIdx = (int) loopPos;
        float frac = (float) (loopPos - lineIdx);
        float fade = sin(frac * PI);

        pushMatrix();
        textAlign(CENTER, CENTER);
        textSize(14);
        fill(lerpColor(primaryCol, secondaryCol, 0.5f), fade * 235);
        text("♪  " + lyrics[lineIdx] + "  ♪", cx, y);
        popMatrix();
    }

    private void drawCassetteWidget(float x, float y, int bgCol, int primaryCol, int secondaryCol) {
        pushMatrix();
        translate(x, y);

        stroke(secondaryCol, 180);
        strokeWeight(2);
        fill(bgCol, 220);
        rect(0, 0, 210, 125, 10);

        noStroke();
        fill(primaryCol, 220);
        rect(12, 12, 186, 30, 5);

        fill(bgCol);
        textAlign(LEFT, CENTER);
        textSize(11);
        text(trackNames[currentTrack], 20, 27);

        fill(10, 2, 22);
        stroke(secondaryCol, 120);
        rect(30, 50, 150, 38, 6);

        drawTapeSpool(65, 69, vinylAngle * 1.6f, secondaryCol, primaryCol);
        drawTapeSpool(145, 69, vinylAngle * 1.6f, secondaryCol, primaryCol);

        boolean hoverNext = mouseX >= x + 12 && mouseX <= x + 198 && mouseY >= y + 95 && mouseY <= y + 117;
        noStroke();
        fill(hoverNext ? secondaryCol : color(255, 255, 255, 35));
        rect(12, 95, 186, 22, 5);

        fill(hoverNext ? bgCol : color(255));
        textAlign(CENTER, CENTER);
        textSize(11);
        text("NEXT TRACK  >>", 105, 106);

        popMatrix();
    }

    private void drawTapeSpool(float sx, float sy, float angle, int ringCol, int toothCol) {
        pushMatrix();
        translate(sx, sy);
        rotate(angle);
        noStroke();
        fill(ringCol, 200);
        circle(0, 0, 24);
        fill(10, 2, 22);
        circle(0, 0, 12);
        stroke(toothCol);
        strokeWeight(2);
        for (int i = 0; i < 6; i++) {
            float a = i * PI / 3f;
            line(cos(a) * 4, sin(a) * 4, cos(a) * 8, sin(a) * 8);
        }
        popMatrix();
    }

    private void drawFivePointStar(float x, float y, float radius1, float radius2, int col, float alpha) {
        pushMatrix();
        translate(x, y);
        rotate(-HALF_PI);
        noStroke();
        fill(col, alpha);
        float angle = TWO_PI / 5f;
        float halfAngle = angle / 2.0f;
        beginShape();
        for (float a = 0; a < TWO_PI; a += angle) {
            vertex(cos(a) * radius2, sin(a) * radius2);
            vertex(cos(a + halfAngle) * radius1, sin(a + halfAngle) * radius1);
        }
        endShape(CLOSE);
        popMatrix();
    }

    private void drawFourPointStar(float x, float y, float r, int col, float alpha) {
        pushMatrix();
        translate(x, y);
        noStroke();
        fill(col, alpha);
        beginShape();
        vertex(0, -r);
        vertex(r * 0.25f, -r * 0.25f);
        vertex(r, 0);
        vertex(r * 0.25f, r * 0.25f);
        vertex(0, r);
        vertex(-r * 0.25f, r * 0.25f);
        vertex(-r, 0);
        vertex(-r * 0.25f, -r * 0.25f);
        endShape(CLOSE);
        popMatrix();
    }

    private void drawTonearm(float pivotX, float pivotY, float angle, int accentCol, int headCol) {
        pushMatrix();
        translate(pivotX, pivotY);
        rotate(angle);

        noStroke();
        fill(220, 220, 235);
        circle(0, 0, 36);
        fill(accentCol);
        circle(0, 0, 18);

        stroke(230, 235, 245);
        strokeWeight(5);
        line(0, 0, -45, 210);

        translate(-45, 210);
        rotate(0.35f);
        noStroke();
        fill(headCol);
        rect(-9, -4, 18, 28, 4);

        fill(tonearmOnRecord ? accentCol : color(120));
        circle(0, 18, 5);
        popMatrix();
    }

    private float[] getTonearmTipPos(float pivotX, float pivotY, float angle) {
        float armAngle = angle + atan2(210, -45);
        float armLen = dist(0, 0, -45, 210);
        return new float[]{pivotX + cos(armAngle) * armLen, pivotY + sin(armAngle) * armLen};
    }

    private void spawnShootingStar() {
        shootingStars.add(new ShootingStar(
                random(width * 0.3f, width * 0.95f),
                random(20, height * 0.35f),
                random(-9f, -5.5f),
                random(3.5f, 6.5f)
        ));
    }

    private void switchTrack(int newTrack) {
        currentTrack = newTrack % trackNames.length;
        activeTrackIndex = currentTrack;
        float cx = width / 2f + 75;
        float cy = height / 2f + 5;
        ripples.add(new Ripple(115, 255, "Now Playing: " + trackNames[currentTrack]));
        spawnShootingStar();
        for (int i = 0; i < 14; i++) {
            float a = random(TWO_PI);
            float spd = random(1.5f, 4f);
            sparkles.add(new Sparkle(cx, cy, cos(a) * spd, sin(a) * spd, i % 2 == 0 ? color(255, 77, 141) : color(0, 229, 255)));
        }
    }

    @Override
    public void mousePressed() {
        if (blackoutMode) {
            if (dist(mouseX, mouseY, RETURN_STAR_X, RETURN_STAR_Y) < 28) {
                returnToMainPlayer();
                return;
            }

            patternPulses.add(new PatternPulse(mouseX, mouseY, random(1) > 0.5f));
            for (int i = 0; i < 12; i++) {
                float a = random(TWO_PI);
                float spd = random(1.5f, 4.5f);
                int sparkCol = i % 2 == 0 ? color(255, 50, 145) : color(0, 240, 255);
                sparkles.add(new Sparkle(mouseX, mouseY, cos(a) * spd, sin(a) * spd, sparkCol));
            }
            return;
        }

        if (activeSuperstar != null && dist(mouseX, mouseY, activeSuperstar.currentX, activeSuperstar.y) < 32) {
            triggerSuperstarBlackout();
            return;
        }

        float cx = width / 2f + 75;
        float cy = height / 2f + 5;
        float pivotX = cx + 195;
        float pivotY = cy - 125;
        prevMouseAngle = atan2(mouseY - cy, mouseX - cx);

        float[] tip = getTonearmTipPos(pivotX, pivotY, tonearmAngle);
        if (dist(mouseX, mouseY, pivotX, pivotY) < 28 || dist(mouseX, mouseY, tip[0], tip[1]) < 32) {
            draggingTonearm = true;
            return;
        }

        if (mouseX >= 34 && mouseX <= 220 && mouseY >= 117 && mouseY <= 139) {
            switchTrack(currentTrack + 1);
            return;
        }

        if (mouseX >= 25 && mouseX <= 229 && mouseY >= 168 && mouseY <= 442) {
            polaroidFlipped = !polaroidFlipped;
            return;
        }

        if (mouseY >= 495 && mouseY <= 543) {
            if (mouseX >= 34 && mouseX <= 92) {
                lofiFilterOn = !lofiFilterOn;
                return;
            } else if (mouseX >= 98 && mouseX <= 156) {
                heavyCrackleOn = !heavyCrackleOn;
                return;
            } else if (mouseX >= 162 && mouseX <= 220) {
                beatGrooveOn = !beatGrooveOn;
                return;
            }
        }

        if (dist(mouseX, mouseY, cx, cy) < 50 && tonearmOnRecord) {
            String[] currentList = trackLyrics[currentTrack];
            ripples.add(new Ripple(110, 255, currentList[(int) random(currentList.length)]));
        }
    }

    @Override
    public void mouseReleased() {
        draggingTonearm = false;
    }

    @Override
    public void keyPressed() {
        if (key == ' ') {
            frenchExitTheme = !frenchExitTheme;
            ripples.add(new Ripple(110, 255, frenchExitTheme ? "French Exit Mode" : "Who Really Cares Mode"));
        } else if (key == '1') {
            switchTrack(0);
        } else if (key == '2') {
            switchTrack(1);
        } else if (key == '3') {
            switchTrack(2);
        } else if (key == 's' || key == 'S') {
            spawnSuperstar();
        } else if (key == 'b' || key == 'B') {
            returnToMainPlayer();
        }
    }

    private void startRetroAudioEngine() {
        Thread audioThread = new Thread(() -> {
            try {
                float sampleRate = 44100f;
                AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                line.open(format, 2048);
                line.start();

                byte[] buffer = new byte[512];
                double phase = 0;
                double filteredSample = 0;
                float smoothGain = 1.0f;
                int waveIdx = 0;

                double[][][] allTracks = {
                        {
                                {174.61, 220.00, 261.63, 329.63},
                                {164.81, 196.00, 246.94, 293.66},
                                {146.83, 174.61, 220.00, 261.63},
                                {130.81, 164.81, 196.00, 246.94}
                        },
                        {
                                {220.00, 261.63, 329.63, 392.00},
                                {146.83, 174.61, 220.00, 261.63},
                                {196.00, 246.94, 293.66, 349.23},
                                {130.81, 164.81, 196.00, 246.94}
                        },
                        {
                                {155.56, 196.00, 233.08, 293.66},
                                {130.81, 155.56, 196.00, 233.08},
                                {174.61, 207.65, 261.63, 311.13},
                                {233.08, 293.66, 349.23, 415.30}
                        }
                };

                while (running) {
                    double[][] chords = allTracks[activeTrackIndex];
                    float targetGain = tonearmOnRecord ? 1.0f : 0.0f;

                    for (int i = 0; i < buffer.length; i += 2) {
                        smoothGain += (targetGain - smoothGain) * 0.002f;
                        phase += currentPlaybackRate / sampleRate;
                        if (phase < 0) phase += 8.0;
                        sharedPhase = phase;

                        int chordIdx = ((int) (phase / 2.0)) % chords.length;
                        if (chordIdx < 0) chordIdx += chords.length;
                        double[] notes = chords[chordIdx];

                        double sample = 0;
                        double tapeWobble = 1.0 + 0.0045 * Math.sin(phase * 18.0);

                        for (double freq : notes) {
                            sample += Math.sin(2.0 * Math.PI * freq * tapeWobble * phase) * 0.13;
                        }

                        double bassFreq = notes[0] * 0.5;
                        sample += Math.sin(2.0 * Math.PI * bassFreq * phase) * 0.17;

                        if (beatGrooveOn) {
                            double beatFrac = (phase * 2.0) % 1.0;
                            if (beatFrac < 0) beatFrac += 1.0;
                            if (beatFrac < 0.08) {
                                double kickEnv = 1.0 - (beatFrac / 0.08);
                                sample += Math.sin(2.0 * Math.PI * (52.0 + kickEnv * 45.0) * beatFrac) * kickEnv * 0.22;
                            }
                            if (beatFrac > 0.48 && beatFrac < 0.53) {
                                sample += (Math.random() - 0.5) * 0.09;
                            }
                        }

                        double crackleProb = heavyCrackleOn ? 0.018 : 0.0045;
                        if (Math.random() < crackleProb) {
                            sample += (Math.random() - 0.5) * (heavyCrackleOn ? 0.48 : 0.32);
                        }
                        if (needleDropCrackle > 0.01f) {
                            sample += (Math.random() - 0.5) * 0.65 * needleDropCrackle;
                            needleDropCrackle *= 0.9992f;
                        }

                        double alpha = lofiFilterOn ? 0.16 : 0.85;
                        filteredSample = filteredSample + alpha * (sample - filteredSample);

                        double finalSample = filteredSample * smoothGain;
                        audioWaveform[waveIdx] = (float) finalSample;
                        waveIdx = (waveIdx + 1) % audioWaveform.length;

                        short pcm = (short) (Math.max(-1.0, Math.min(1.0, finalSample)) * 16000);
                        buffer[i] = (byte) (pcm & 0xFF);
                        buffer[i + 1] = (byte) ((pcm >> 8) & 0xFF);
                    }
                    line.write(buffer, 0, buffer.length);
                }
                line.drain();
                line.close();
            } catch (Exception ignored) {
            }
        });
        audioThread.setDaemon(true);
        audioThread.start();
    }

    @Override
    public void exit() {
        running = false;
        super.exit();
    }

    static class PatternPulse {
        float x, y, radius = 15, alpha = 220;
        boolean isPink;

        PatternPulse(float x, float y, boolean isPink) {
            this.x = x;
            this.y = y;
            this.isPink = isPink;
        }
    }

    static class Superstar {
        float x, y, currentX;
        float fallSpeed;
        float rotation = 0;

        Superstar(float x, float y, float fallSpeed) {
            this.x = x;
            this.currentX = x;
            this.y = y;
            this.fallSpeed = fallSpeed;
        }
    }

    static class Ripple {
        float radius, alpha;
        String text;

        Ripple(float radius, float alpha, String text) {
            this.radius = radius;
            this.alpha = alpha;
            this.text = text;
        }
    }

    static class FallingStarStrand {
        float x, y, size, fallSpeed, threadLength, phase;
        boolean isPink;

        FallingStarStrand(float x, float y, float size, boolean isPink) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.isPink = isPink;
            this.fallSpeed = (float) (0.7 + Math.random() * 1.2);
            this.threadLength = (float) (55 + Math.random() * 80);
            this.phase = (float) (Math.random() * Math.PI * 2);
        }
    }

    static class ShootingStar {
        float x, y, vx, vy, alpha = 255;

        ShootingStar(float x, float y, float vx, float vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }

    static class Sparkle {
        float x, y, vx, vy, size = 7, alpha = 255;
        int col;

        Sparkle(float x, float y, float vx, float vy, int col) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.col = col;
        }
    }
}