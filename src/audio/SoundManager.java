package audio;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Procedural retro sound synthesizer and sound manager using javax.sound.sampled.
 * Generates and caches authentic 8/16-bit arcade sound effects modeled after Bfxr parameters
 * (square/sawtooth waves, frequency slides, bitcrushing/noise bursts, and pitch jumps)
 * with zero external dependencies. Also provides a looping retro chiptune BGM generator.
 */
public final class SoundManager {
    public enum Sound {
        SLASH,
        BOW_SHOOT,
        GUN_SHOOT,
        MAGIC_CAST,
        DASH,
        HIT,
        PLAYER_HURT,
        JUMP,
        DOUBLE_JUMP,
        PURCHASE,
        UI_CLICK,
        COIN,
        CHEST_OPEN,
        BOSS_ROAR,
        ROOM_CLEAR,
        FOOD_EAT,
        EXPLOSION,
        PARRY_CLANG,
        GARAND_PING,
        RELOAD_START,
        RELOAD_DONE,
        SHOTGUN_BLAST,
        RIFLE_SHOT,
        HOLY_SHIELD,
        ARCANE_BURST,
        WAVE_SPAWN,
        STEAM_BURST,
        POTION_DRINK,
        DOOR_UNLOCK,
        ARCANE_CHARGE_LOW,
        ARCANE_CHARGE_MID,
        ARCANE_CHARGE_HIGH,
        ARCANE_ZAP
    }

    public enum BgmTheme {
        TAVERN,
        AMBIENT,
        DARK_AMBIENT,
        BATTLE,
        FINAL_BOSS_METAL,
        DUNGEON,
        STAGE_0_ROYAL,
        STAGE_1_2_FRONTIER,
        STAGE_3_RUINS,
        STAGE_4_CAVERNS,
        STAGE_5_FOUNDRY,
        STAGE_6_CISTERNS,
        STAGE_7_COURTYARD,
        STAGE_8_CITADEL,
        STAGE_BOSS
    }

    private static final class BgmTrack {
        final AudioFormat format;
        final byte[] pcmData;
        final boolean embedded;

        BgmTrack(AudioFormat format, byte[] pcmData, boolean embedded) {
            this.format = format;
            this.pcmData = pcmData;
            this.embedded = embedded;
        }
    }

    private static final Map<BgmTheme, String> EMBEDDED_BGM_RESOURCES = new EnumMap<>(BgmTheme.class);
    static {
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.TAVERN,             "/resources/audio/bgm_title_tavern.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.AMBIENT,            "/resources/audio/bgm_explore.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.DARK_AMBIENT,       "/resources/audio/bgm_dark_dungeon.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.BATTLE,             "/resources/audio/bgm_combat.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.FINAL_BOSS_METAL,   "/resources/audio/bgm_boss.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.STAGE_0_ROYAL,      "/resources/audio/bgm_title_tavern.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.STAGE_1_2_FRONTIER, "/resources/audio/bgm_explore.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.STAGE_4_CAVERNS,    "/resources/audio/bgm_dark_dungeon.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.STAGE_7_COURTYARD,  "/resources/audio/bgm_combat.wav");
        EMBEDDED_BGM_RESOURCES.put(BgmTheme.STAGE_BOSS,         "/resources/audio/bgm_boss.wav");
    }

    private static final int SAMPLE_RATE = 22050;
    private static final long SFX_COOLDOWN_NS = 35_000_000L;
    private static final Map<Sound, byte[]> soundData = new HashMap<>();
    private static final Map<BgmTheme, BgmTrack> bgmCache = new EnumMap<>(BgmTheme.class);
    private static final long[] lastSfxNs = new long[Sound.values().length];
    private static volatile boolean soundEnabled = true;

    private static final ExecutorService BGM_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sound-bgm");
        t.setDaemon(true);
        return t;
    });
    private static final ExecutorService SFX_EXEC = Executors.newFixedThreadPool(6, r -> {
        Thread t = new Thread(r, "sound-sfx");
        t.setDaemon(true);
        return t;
    });

    // Background Music (16-bit signed mono PCM for warm, clean audio; accessed only on BGM_EXEC)
    private static Clip bgmClip;
    private static byte[] tavernBgmData;
    private static byte[] ambientBgmData;
    private static byte[] battleBgmData;
    private static byte[] finalBossMetalBgmData;
    private static BgmTheme activeClipTheme;
    private static volatile BgmTheme requestedTheme = BgmTheme.TAVERN;
    private static volatile boolean bgmStarted = false;
    private static final AtomicLong bgmGeneration = new AtomicLong(0);
    private static final AtomicBoolean gainUpdatePending = new AtomicBoolean(false);

    static {
        try {
            generateAllSounds();
            generateTavernBgm();
            generateAmbientBgm();
            generateBattleBgm();
            generateFinalBossMetalBgm();
        } catch (Throwable t) {
            soundEnabled = false;
        }
    }

    private SoundManager() {}

    public static void init() {
        setBgmTheme(BgmTheme.TAVERN);
    }

    public static void play(Sound s) {
        if (!soundEnabled || s == null) return;
        double vol = AudioSettings.getEffectiveSfxVolume();
        if (vol <= 0.001) return;

        long now = System.nanoTime();
        int ord = s.ordinal();
        long prev = lastSfxNs[ord];
        if (now - prev < SFX_COOLDOWN_NS) return;
        lastSfxNs[ord] = now;

        byte[] raw = soundData.get(s);
        if (raw == null) return;

        // Apply volume scaling to 8-bit unsigned PCM samples
        byte[] scaled = new byte[raw.length];
        for (int i = 0; i < raw.length; i++) {
            int original = (raw[i] & 0xFF) - 128;
            int scaledVal = (int) Math.round(original * vol);
            scaled[i] = (byte) Math.max(0, Math.min(255, 128 + scaledVal));
        }

        SFX_EXEC.execute(() -> {
            try {
                AudioFormat format = new AudioFormat(SAMPLE_RATE, 8, 1, false, false);
                final Clip clip = AudioSystem.getClip();
                clip.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) {
                        try {
                            clip.close();
                        } catch (Throwable ignored) {}
                    }
                });
                clip.open(format, scaled, 0, scaled.length);
                clip.start();
            } catch (Throwable ignored) {
                // Ignore audio hardware unavailability
            }
        });
    }

    public static void setBgmTheme(BgmTheme theme) {
        if (!soundEnabled || theme == null) return;
        BgmTheme normalized = (theme == BgmTheme.DUNGEON) ? BgmTheme.BATTLE : theme;
        // Lock-free fast-path so 60 Hz syncBgm calls never touch audio hardware when unchanged
        if (bgmStarted && normalized == requestedTheme) {
            return;
        }
        requestedTheme = normalized;
        bgmStarted = true;
        final long gen = bgmGeneration.incrementAndGet();
        BGM_EXEC.execute(() -> switchBgmOnWorker(normalized, gen));
    }

    public static void startBgm() {
        setBgmTheme(requestedTheme);
    }

    public static void stopBgm() {
        bgmStarted = false;
        bgmGeneration.incrementAndGet();
        BGM_EXEC.execute(() -> {
            if (bgmClip != null) {
                try {
                    bgmClip.stop();
                    bgmClip.close();
                } catch (Throwable ignored) {}
                bgmClip = null;
            }
            activeClipTheme = null;
        });
    }

    public static void applyAudioSettings() {
        if (!soundEnabled || !bgmStarted) return;
        if (gainUpdatePending.compareAndSet(false, true)) {
            BGM_EXEC.execute(() -> {
                gainUpdatePending.set(false);
                applyGainOnWorker();
            });
        }
    }

    public static BgmTheme getRequestedTheme() {
        return requestedTheme;
    }

    /**
     * Resolves the stage-appropriate BGM theme across Stages 0..8 and Boss encounters.
     * Uses internal classpath tracks plus procedural stage-themed compositions seamlessly.
     */
    public static BgmTheme themeForStage(int stageNumber, boolean isBossRoom, boolean isFinalBossRoom,
                                         boolean inCutscene, boolean isCleared) {
        if (isFinalBossRoom) {
            if (inCutscene) return BgmTheme.STAGE_8_CITADEL;
            if (!isCleared) return BgmTheme.FINAL_BOSS_METAL;
            return BgmTheme.STAGE_0_ROYAL;
        }
        if (isBossRoom && !isCleared) {
            return BgmTheme.STAGE_BOSS;
        }
        switch (stageNumber) {
            case 0:  return BgmTheme.STAGE_0_ROYAL;
            case 1:
            case 2:  return BgmTheme.STAGE_1_2_FRONTIER;
            case 3:  return BgmTheme.STAGE_3_RUINS;
            case 4:  return BgmTheme.STAGE_4_CAVERNS;
            case 5:  return BgmTheme.STAGE_5_FOUNDRY;
            case 6:  return BgmTheme.STAGE_6_CISTERNS;
            case 7:  return BgmTheme.STAGE_7_COURTYARD;
            case 8:  return BgmTheme.STAGE_8_CITADEL;
            default: return BgmTheme.AMBIENT;
        }
    }

    private static byte[] getFallbackBgmBytes(BgmTheme theme) {
        if (theme == BgmTheme.TAVERN || theme == BgmTheme.STAGE_0_ROYAL) return tavernBgmData;
        if (theme == BgmTheme.AMBIENT || theme == BgmTheme.DARK_AMBIENT
                || theme == BgmTheme.STAGE_1_2_FRONTIER || theme == BgmTheme.STAGE_4_CAVERNS) return ambientBgmData;
        if (theme == BgmTheme.FINAL_BOSS_METAL || theme == BgmTheme.STAGE_BOSS) return finalBossMetalBgmData;
        if (theme == BgmTheme.STAGE_3_RUINS) return generateStage3RuinsBgm();
        if (theme == BgmTheme.STAGE_5_FOUNDRY) return generateStage5FoundryBgm();
        if (theme == BgmTheme.STAGE_6_CISTERNS) return generateStage6CisternsBgm();
        if (theme == BgmTheme.STAGE_8_CITADEL) return generateStage8CitadelBgm();
        return battleBgmData;
    }

    /**
     * Loads an embedded music resource from the internal classpath (/resources/audio/*.wav)
     * with automatic fallback to procedural chiptune BGM if unavailable.
     */
    private static BgmTrack resolveBgmTrack(BgmTheme theme) {
        BgmTrack cached = bgmCache.get(theme);
        if (cached != null) return cached;

        String resPath = EMBEDDED_BGM_RESOURCES.get(theme);
        if (resPath != null) {
            try (InputStream raw = SoundManager.class.getResourceAsStream(resPath)) {
                if (raw != null) {
                    try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                        AudioFormat baseFmt = ais.getFormat();
                        AudioFormat pcmFmt = new AudioFormat(
                                AudioFormat.Encoding.PCM_SIGNED,
                                baseFmt.getSampleRate(),
                                16,
                                baseFmt.getChannels(),
                                baseFmt.getChannels() * 2,
                                baseFmt.getSampleRate(),
                                false);
                        try (AudioInputStream pcmStream = baseFmt.matches(pcmFmt)
                                ? ais
                                : AudioSystem.getAudioInputStream(pcmFmt, ais)) {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            byte[] buf = new byte[16384];
                            int n;
                            while ((n = pcmStream.read(buf)) > 0) {
                                baos.write(buf, 0, n);
                            }
                            byte[] bytes = baos.toByteArray();
                            if (bytes.length > 0) {
                                BgmTrack track = new BgmTrack(pcmStream.getFormat(), bytes, true);
                                bgmCache.put(theme, track);
                                return track;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
                // Fall back to procedural BGM below
            }
        }

        byte[] fallback = getFallbackBgmBytes(theme);
        if (fallback == null) return null;
        BgmTrack fbTrack = new BgmTrack(new AudioFormat(SAMPLE_RATE, 16, 1, true, false), fallback, false);
        bgmCache.put(theme, fbTrack);
        return fbTrack;
    }

    /** Returns true if an embedded classpath audio resource exists for the given theme. */
    public static boolean hasEmbeddedResource(BgmTheme theme) {
        String path = EMBEDDED_BGM_RESOURCES.get(theme);
        if (path == null) return false;
        try (InputStream is = SoundManager.class.getResourceAsStream(path)) {
            return is != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void switchBgmOnWorker(BgmTheme theme, long gen) {
        if (gen != bgmGeneration.get() || !soundEnabled) return;
        if (bgmClip != null && activeClipTheme == theme) {
            applyGainOnWorker();
            return;
        }
        if (bgmClip != null) {
            try {
                bgmClip.stop();
                bgmClip.close();
            } catch (Throwable ignored) {}
            bgmClip = null;
        }
        activeClipTheme = null;

        BgmTrack track = resolveBgmTrack(theme);
        if (track == null || track.pcmData == null || gen != bgmGeneration.get()) return;
        try {
            Clip next = AudioSystem.getClip();
            next.open(track.format, track.pcmData, 0, track.pcmData.length);
            next.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip = next;
            activeClipTheme = theme;
            applyGainOnWorker();
        } catch (Throwable ignored) {
            // Audio hardware unavailable
        }
    }

    private static void applyGainOnWorker() {
        if (bgmClip == null) return;
        try {
            double vol = AudioSettings.getEffectiveBgmVolume();
            if (vol <= 0.001) {
                if (bgmClip.isRunning()) bgmClip.stop();
                return;
            }
            if (!bgmClip.isRunning()) {
                bgmClip.start();
            }
            if (bgmClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) bgmClip.getControl(FloatControl.Type.MASTER_GAIN);
                float min = gain.getMinimum();
                float max = gain.getMaximum();
                float dB = (float) (Math.log10(Math.max(0.0001, vol)) * 20.0);
                gain.setValue(Math.max(min, Math.min(max, dB)));
            }
        } catch (Throwable ignored) {}
    }

    private static void generateAllSounds() {
        // Bfxr: Jump - rising square wave sweep with fast attack
        soundData.put(Sound.JUMP, synthBfxrJump(0.12, 160, 440));

        // Bfxr: Double Jump - two-step rising pitch jump (square + sub harmonic)
        soundData.put(Sound.DOUBLE_JUMP, synthBfxrDoubleJump(0.15, 280, 580));

        // Bfxr: Dash - low-pass filtered noise burst + rapid downward sweep whoosh
        soundData.put(Sound.DASH, synthBfxrDash(0.18));

        // Bfxr: Melee Slash - filtered noise sweep with crisp metallic bite
        soundData.put(Sound.SLASH, synthBfxrSlash(0.12, 900, 240));

        // Bfxr: Bow Shoot - twangy triangle wave sweep down
        soundData.put(Sound.BOW_SHOOT, synthToneSweep(0.14, 460, 160, true));

        // Bfxr: Gunshot - punchy explosive crack with low rumble
        soundData.put(Sound.GUN_SHOOT, synthGunshot(0.16));

        // Bfxr: Magic Cast - shimmering dual-frequency sine chime
        soundData.put(Sound.MAGIC_CAST, synthMagic(0.24));

        // Bfxr: Hit - low sub-thump + sharp impact noise
        soundData.put(Sound.HIT, synthBfxrHit(0.11));

        // Bfxr: Player Hurt - crunchy distorted square wave drop with bitcrush
        soundData.put(Sound.PLAYER_HURT, synthBfxrPlayerHurt(0.22));

        // Bfxr: Purchase Item - happy ascending 3-note arpeggio chime
        soundData.put(Sound.PURCHASE, synthBfxrPurchase());

        // Bfxr: UI Click - crisp high square blip
        soundData.put(Sound.UI_CLICK, synthBfxrUiClick(0.04, 880));

        // Bfxr: Coin Pickup - classic rapid 2-tone pitch jump
        soundData.put(Sound.COIN, synthChime(new double[]{987.77, 1318.51}, 0.14));

        // Bfxr: Chest Open - major chord arpeggio fanfare
        soundData.put(Sound.CHEST_OPEN, synthChime(new double[]{523.25, 659.25, 783.99, 1046.50}, 0.35));

        // Bfxr: Boss Roar - deep growling sawtooth wave through low-pass filter
        soundData.put(Sound.BOSS_ROAR, synthBossRoar(0.65));

        // Bfxr: Room Clear - triumphant 4-note victory chime
        soundData.put(Sound.ROOM_CLEAR, synthChime(new double[]{440, 554, 659, 880}, 0.45));

        // Bfxr: Food Eat - retro crunch + bell tone
        soundData.put(Sound.FOOD_EAT, synthFoodEat(0.25));

        // Bfxr: Explosion - heavy low-end rumble with noise decay
        soundData.put(Sound.EXPLOSION, synthExplosion(0.38));

        // Parry Clang - sharp high-impact steel-on-steel ring + sub thump
        soundData.put(Sound.PARRY_CLANG, synthParryClang(0.28));

        // M1 Garand Clip Eject Ping - crisp multi-harmonic resonant steel chime
        soundData.put(Sound.GARAND_PING, synthGarandPing(0.68));

        // Weapon Reload Start / Finish mechanical snaps
        soundData.put(Sound.RELOAD_START, synthMechanicalClick(0.11, 520, 290));
        soundData.put(Sound.RELOAD_DONE, synthReloadLock(0.16));

        // Shotgun Blast - heavy spread roar
        soundData.put(Sound.SHOTGUN_BLAST, synthShotgunBlast(0.26));

        // Enforcer / Precision Rifle Shot - supersonic crack + punch
        soundData.put(Sound.RIFLE_SHOT, synthRifleShot(0.20));

        // Knight Holy Shield activation shimmer
        soundData.put(Sound.HOLY_SHIELD, synthHolyShield(0.36));

        // Scholar Arcane Burst beam/nova discharge
        soundData.put(Sound.ARCANE_BURST, synthArcaneBurst(0.38));

        // Enemy Wave Spawn omen pulse
        soundData.put(Sound.WAVE_SPAWN, synthWaveSpawn(0.30));

        // Steam Jet Burst & Scald hiss
        soundData.put(Sound.STEAM_BURST, synthSteamBurst(0.28));

        // Potion Drink bubbly chime
        soundData.put(Sound.POTION_DRINK, synthChime(new double[]{440.0, 587.33, 880.0}, 0.24));

        // Grand Castle Door heavy iron unlock & swing
        soundData.put(Sound.DOOR_UNLOCK, synthDoorUnlock(0.55));

        // Scholar Arcane Channeling Hum (3 rising pitch tiers) & Impact/Zap SFX
        soundData.put(Sound.ARCANE_CHARGE_LOW,  synthArcaneCharge(0.22, 220.0, 310.0, 0.72));
        soundData.put(Sound.ARCANE_CHARGE_MID,  synthArcaneCharge(0.22, 340.0, 520.0, 0.88));
        soundData.put(Sound.ARCANE_CHARGE_HIGH, synthArcaneCharge(0.26, 560.0, 880.0, 1.00));
        soundData.put(Sound.ARCANE_ZAP,         synthArcaneZap(0.18));
    }

    // =========================================================================
    // BFXR-Style Synthesizers
    // =========================================================================

    /** Bfxr Jump: Square wave with rapid upward frequency slide and exponential decay */
    private static byte[] synthBfxrJump(double duration, double fStart, double fEnd) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double f = fStart + (fEnd - fStart) * Math.pow(t, 0.7);
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double env = (1.0 - t) * (t < 0.05 ? t / 0.05 : 1.0);
            // Square wave with 50% duty cycle
            double wave = Math.sin(phase) >= 0 ? 1.0 : -1.0;
            // Add subtle 2nd harmonic
            wave += 0.3 * (Math.sin(phase * 2) >= 0 ? 1.0 : -1.0);
            int val = (int) (128 + 90 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Double Jump: Sudden upward pitch jump midway with pulse wave sparkle */
    private static byte[] synthBfxrDoubleJump(double duration, double f1, double f2) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            // Pitch jump at 35% mark
            double f = (t < 0.35) ? (f1 + 100 * t) : (f2 + 150 * (t - 0.35));
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double env = (1.0 - t) * (t < 0.04 ? t / 0.04 : 1.0);
            // 25% duty pulse wave for crisp arcade pop
            double wave = (phase % (2.0 * Math.PI) < 0.5 * Math.PI) ? 1.0 : -0.33;
            int val = (int) (128 + 95 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Dash: Noise sweep + high-speed resonant frequency slide */
    private static byte[] synthBfxrDash(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(42);
        double filter = 0;
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.sin(t * Math.PI);
            double noise = r.nextDouble() * 2 - 1;
            // Dynamic lowpass cutoff sliding down
            double cutoff = 0.35 * (1.0 - t * 0.7);
            filter += cutoff * (noise - filter);
            // Downward pitch slide tone for whoosh
            double f = 600 - 350 * t;
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double whoosh = Math.sin(phase);
            double wave = filter * 0.7 + whoosh * 0.5;
            int val = (int) (128 + 105 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Slash: Metallic noise burst sweep */
    private static byte[] synthBfxrSlash(double duration, double f0, double f1) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(7);
        double filter = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.pow(1.0 - t, 1.2) * (t < 0.05 ? t / 0.05 : 1.0);
            double cutoff = (f0 + (f1 - f0) * t) / SAMPLE_RATE;
            filter += cutoff * (r.nextDouble() * 2 - 1 - filter);
            // Bitcrushed edge
            int steps = 12;
            double stepped = Math.round(filter * steps) / (double) steps;
            int val = (int) (128 + 115 * stepped * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Player Hurt: Heavy distorted square wave drop with crunch */
    private static byte[] synthBfxrPlayerHurt(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(99);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.exp(-t * 9);
            double f = 190 - 110 * t;
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double sq = Math.sin(phase) >= 0 ? 0.7 : -0.7;
            double noise = (r.nextDouble() * 2 - 1) * 0.4;
            double wave = sq + noise;
            int val = (int) (128 + 110 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Hit: Punchy low-end impact with sub thump */
    private static byte[] synthBfxrHit(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(15);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.exp(-t * 24);
            double f = 140 - 80 * t;
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double sub = Math.sin(phase);
            double noise = (r.nextDouble() * 2 - 1) * 0.45;
            double wave = sub * 0.75 + noise * 0.45;
            int val = (int) (128 + 120 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Bfxr Purchase: Happy ascending arpeggio chime (C5 -> E5 -> G5) */
    private static byte[] synthBfxrPurchase() {
        double[] freqs = {523.25, 659.25, 783.99};
        double totalDuration = 0.28;
        int samples = (int) (totalDuration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        int noteSamples = samples / freqs.length;

        for (int n = 0; n < freqs.length; n++) {
            double f = freqs[n];
            int start = n * noteSamples;
            int end = (n == freqs.length - 1) ? samples : (n + 1) * noteSamples;
            for (int i = start; i < end; i++) {
                double t = (double) (i - start) / (samples - start);
                double env = Math.exp(-t * 6);
                double phase = 2.0 * Math.PI * f * (double) i / SAMPLE_RATE;
                // Triangle wave + subtle chime harmonic
                double tri = (2.0 / Math.PI) * Math.asin(Math.sin(phase));
                double bell = 0.25 * Math.sin(phase * 2);
                int val = (int) (128 + 95 * (tri + bell) * env);
                b[i] = (byte) Math.max(0, Math.min(255, val));
            }
        }
        return b;
    }

    /** Bfxr UI Click: Crisp high square wave blip */
    private static byte[] synthBfxrUiClick(double duration, double freq) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.exp(-t * 40);
            double wave = Math.sin(phase) >= 0 ? 0.8 : -0.8;
            int val = (int) (128 + 80 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    // =========================================================================
    // Existing Synthesizer Helpers
    // =========================================================================

    private static byte[] synthToneSweep(double duration, double fStart, double fEnd, boolean triangle) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double f = fStart + (fEnd - fStart) * t;
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double env = 1.0 - t;
            double wave = triangle ? (2.0 / Math.PI) * Math.asin(Math.sin(phase)) : Math.sin(phase);
            int val = (int) (128 + 100 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthGunshot(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(99);
        double low = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.exp(-t * 18);
            double noise = r.nextDouble() * 2 - 1;
            low += 0.15 * (noise - low);
            double wave = noise * 0.7 + low * 0.8 + Math.sin(2 * Math.PI * 90 * t) * 0.6;
            int val = (int) (128 + 120 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthMagic(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.sin(t * Math.PI) * (1.0 - t * 0.4);
            double f1 = 580 + 300 * Math.sin(t * 15);
            double f2 = 880 + 200 * t;
            double wave = 0.5 * Math.sin(2 * Math.PI * f1 * t) + 0.5 * Math.sin(2 * Math.PI * f2 * t);
            int val = (int) (128 + 100 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthChime(double[] freqs, double totalDuration) {
        int samples = (int) (totalDuration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        int noteSamples = samples / freqs.length;

        for (int n = 0; n < freqs.length; n++) {
            double f = freqs[n];
            int start = n * noteSamples;
            int end = (n == freqs.length - 1) ? samples : (n + 1) * noteSamples;
            for (int i = start; i < end; i++) {
                double t = (double) (i - start) / (samples - start);
                double env = Math.exp(-t * 5);
                double wave = Math.sin(2 * Math.PI * f * (double) i / SAMPLE_RATE);
                wave += 0.3 * Math.sin(4 * Math.PI * f * (double) i / SAMPLE_RATE);
                int val = (int) (128 + 90 * wave * env);
                b[i] = (byte) Math.max(0, Math.min(255, val));
            }
        }
        return b;
    }

    private static byte[] synthBossRoar(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(666);
        double filter = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.sin(t * Math.PI);
            double saw = ((i % 240) / 120.0) - 1.0;
            double noise = r.nextDouble() * 2 - 1;
            filter += 0.08 * ((saw * 0.7 + noise * 0.6) - filter);
            int val = (int) (128 + 120 * filter * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthFoodEat(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(123);
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.exp(-t * 10);
            double crunch = (r.nextDouble() * 2 - 1) * ((i / 400) % 2 == 0 ? 1 : 0);
            double chime = Math.sin(2 * Math.PI * 659.25 * t);
            double wave = crunch * 0.6 + chime * 0.5;
            int val = (int) (128 + 95 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthExplosion(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(888);
        double low = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / samples;
            double env = Math.exp(-t * 8);
            double noise = r.nextDouble() * 2 - 1;
            low += 0.05 * (noise - low);
            double wave = low * 1.2 + noise * 0.3 + Math.sin(2 * Math.PI * 55 * t) * 0.5;
            int val = (int) (128 + 120 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    // =========================================================================
    // Medieval BGM Synthesizers (16-bit signed PCM)
    // =========================================================================

    /**
     * Light, soft medieval Tavern theme (G Major, gentle 3/4 waltz at 96 BPM, 15s loop):
     * - Soft wooden flute / recorder melody with gentle vibrato
     * - Plucked lute arpeggios (G - D - Em - C)
     * - Warm upright bass root drone
     */
    private static void generateTavernBgm() {
        double bpm = 96.0;
        int beats = 24; // 8 bars of 3/4 waltz
        double beatDur = 60.0 / bpm;
        double duration = beats * beatDur; // 15.0 seconds
        int totalSamples = (int) (duration * SAMPLE_RATE);
        tavernBgmData = new byte[totalSamples * 2];

        double G2 = 98.00, C3 = 130.81, D3 = 146.83, E3 = 164.81;
        double G3 = 196.00, A3 = 220.00, B3 = 246.94, C4 = 261.63, D4 = 293.66, E4 = 329.63;
        double F4s = 369.99, G4 = 392.00, A4 = 440.00, B4 = 493.88, C5 = 523.25, D5 = 587.33;

        // 24-beat gentle flute melody (0 = rest/sustain)
        double[] melody = {
                G4, A4, B4,    D5, B4, A4,
                G4, E4, G4,    A4, 0,  D4,
                G4, A4, B4,    C5, B4, A4,
                G4, F4s, E4,   G4, 0,  0
        };

        // 8 bars of 3/4 lute chords (1 chord per bar, 3 beats each)
        double[][] barChords = {
                {G3, B3, D4}, // G
                {D3, A3, D4}, // D
                {E3, G3, B3}, // Em
                {D3, A3, D4}, // D
                {G3, B3, D4}, // G
                {C3, G3, C4}, // C
                {D3, A3, F4s},// D7
                {G3, B3, D4}  // G
        };
        double[] barBass = {G2, D3, E3, D3, G2, C3, D3, G2};

        int samplesPerBeat = (int) (beatDur * SAMPLE_RATE);
        double melPhase = 0, bassPhase = 0, lutePhase = 0;
        double lp = 0;

        for (int i = 0; i < totalSamples; i++) {
            int beatIdx = Math.min(beats - 1, i / samplesPerBeat);
            int barIdx = beatIdx / 3;
            int beatInBar = beatIdx % 3;
            double beatFrac = (double) (i % samplesPerBeat) / samplesPerBeat;
            double tSec = (double) i / SAMPLE_RATE;

            // 1. Soft Wooden Flute (sine + warm 2nd harmonic + subtle vibrato)
            double melWave = 0;
            double mf = melody[beatIdx];
            if (mf > 0) {
                double vib = 1.0 + 0.004 * Math.sin(2.0 * Math.PI * 5.0 * tSec);
                melPhase += 2.0 * Math.PI * (mf * vib) / SAMPLE_RATE;
                double attack = Math.min(1.0, beatFrac / 0.12);
                double release = Math.min(1.0, (1.0 - beatFrac) / 0.15);
                double env = attack * release;
                melWave = (Math.sin(melPhase) + 0.16 * Math.sin(melPhase * 2.0) + 0.05 * Math.sin(melPhase * 3.0))
                        * env * 0.24;
            }

            // 2. Plucked Lute Arpeggio (2 plucks per beat)
            int sub = (int) (beatFrac * 2.0);
            double subFrac = (beatFrac * 2.0) - sub;
            double[] chord = barChords[barIdx];
            double lf = chord[(beatInBar * 2 + sub) % chord.length];
            lutePhase += 2.0 * Math.PI * lf / SAMPLE_RATE;
            double luteEnv = Math.exp(-subFrac * 5.5) * Math.min(1.0, subFrac / 0.02);
            double luteWave = (Math.sin(lutePhase) + 0.30 * Math.sin(lutePhase * 2.0) * Math.exp(-subFrac * 8.0))
                    * luteEnv * 0.20;

            // 3. Soft Upright Bass on bar downbeats
            double bf = barBass[barIdx];
            bassPhase += 2.0 * Math.PI * bf / SAMPLE_RATE;
            double barFrac = ((beatInBar + beatFrac) / 3.0);
            double bassEnv = Math.exp(-barFrac * 2.2) * Math.min(1.0, barFrac / 0.02);
            double bassWave = Math.sin(bassPhase) * bassEnv * 0.26;

            double raw = melWave + luteWave + bassWave;
            lp += 0.35 * (raw - lp); // gentle low-pass warmth
            writeSample16(tavernBgmData, i, lp * 0.85);
        }
    }

    /**
     * Driving dark Medieval Battle & Abyssal Combat theme (D Minor, 132 BPM, 16th/8th percussion).
     */
    private static void generateBattleBgm() {
        double bpm = 132.0;
        int beats = 32; // 8 bars of 4/4
        double beatDur = 60.0 / bpm;
        double duration = beats * beatDur;
        int totalSamples = (int) (duration * SAMPLE_RATE);
        battleBgmData = new byte[totalSamples * 2];

        double D2 = 73.42, F2 = 87.31, G2 = 98.00, A2 = 110.00, Bb2 = 116.54, C3 = 130.81;
        double D3 = 146.83, E3 = 164.81, F3 = 174.61, G3 = 196.00, A3 = 220.00, Bb3 = 233.08, Cs4 = 277.18;
        double D4 = 293.66, E4 = 329.63, F4 = 349.23, G4 = 392.00, A4 = 440.00, Bb4 = 466.16, C5 = 523.25;

        double[] melody = {
                D4, 0,  F4, E4,    D4, A3, Bb3, A3,
                G3, A3, Bb3, D4,   Cs4, 0, A3, 0,
                D4, F4, A4, G4,    F4, E4, D4, C5,
                Bb4, A4, G4, F4,   E4, Cs4, D4, 0
        };

        double[] bassRoots = {
                D2, D2, D2, D2,    Bb2, Bb2, A2, A2,
                G2, G2, Bb2, Bb2,  A2, A2, A2, A2,
                D2, D2, F2, F2,    G2, G2, C3, C3,
                Bb2, Bb2, G2, G2,  A2, A2, D2, D2
        };

        double[][] chords = {
                {D3, F3, A3}, {D3, F3, A3}, {Bb2, D3, F3}, {A2, Cs4/2, E3},
                {G2, Bb2, D3}, {Bb2, D3, F3}, {A2, Cs4/2, E3}, {A2, Cs4/2, E3},
                {D3, F3, A3}, {F3, A3, C3*2}, {G3, Bb3, D4}, {C3, E3, G3},
                {Bb2, D3, F3}, {G2, Bb2, D3}, {A2, E3, A3}, {D3, F3, A3}
        };

        int samplesPerBeat = (int) (beatDur * SAMPLE_RATE);
        Random r = new Random(777);
        double melPhase = 0, bassPhase = 0, arpPhase = 0, drumPhase = 0;
        double lp = 0;

        for (int i = 0; i < totalSamples; i++) {
            int beatIdx = Math.min(beats - 1, i / samplesPerBeat);
            double beatFrac = (double) (i % samplesPerBeat) / samplesPerBeat;
            double tSec = (double) i / SAMPLE_RATE;

            // 1. Dark Medieval Reed / Horn Lead
            double melWave = 0;
            double mf = melody[beatIdx];
            if (mf > 0) {
                double vib = 1.0 + 0.003 * Math.sin(2.0 * Math.PI * 4.5 * tSec);
                melPhase += 2.0 * Math.PI * (mf * vib) / SAMPLE_RATE;
                double saw = 2.0 * ((melPhase / (2.0 * Math.PI)) % 1.0) - 1.0;
                double env = Math.min(1.0, beatFrac / 0.08) * Math.exp(-beatFrac * 1.4);
                melWave = (0.55 * Math.sin(melPhase) + 0.35 * saw) * env * 0.25;
            }

            // 2. Deep Organ / Cello Bass Drone
            double bf = bassRoots[beatIdx];
            bassPhase += 2.0 * Math.PI * bf / SAMPLE_RATE;
            double bassSaw = 2.0 * ((bassPhase / (2.0 * Math.PI)) % 1.0) - 1.0;
            double bassWave = (0.65 * Math.sin(bassPhase) + 0.25 * bassSaw) * 0.32;

            // 3. Dark Minor Harpsichord Ostinato (8th-note plucks)
            int sub = (int) (beatFrac * 2.0);
            double subFrac = (beatFrac * 2.0) - sub;
            double[] ch = chords[(beatIdx / 2) % chords.length];
            double af = ch[(beatIdx + sub) % ch.length];
            arpPhase += 2.0 * Math.PI * af / SAMPLE_RATE;
            double arpEnv = Math.exp(-subFrac * 6.0) * Math.min(1.0, subFrac / 0.015);
            double arpWave = ((Math.sin(arpPhase) >= 0 ? 0.5 : -0.5) + 0.5 * Math.sin(arpPhase)) * arpEnv * 0.14;

            // 4. Driving War Drums (kick on 0&2 + syncopated kick + punchy snare on 1&3 + 8th hi-hat)
            double drum = 0;
            if (beatIdx % 2 == 0 && beatFrac < 0.25) {
                double df = 88.0 * Math.exp(-beatFrac * 14.0) + 40.0;
                drumPhase += 2.0 * Math.PI * df / SAMPLE_RATE;
                drum += Math.sin(drumPhase) * Math.exp(-beatFrac * 11.0) * 0.34;
            } else if (beatIdx % 2 == 1 && beatFrac < 0.16) {
                drum += (r.nextDouble() * 2 - 1) * Math.exp(-beatFrac * 18.0) * 0.20;
            }
            if (subFrac < 0.08) {
                drum += (r.nextDouble() * 2 - 1) * Math.exp(-subFrac * 35.0) * 0.08;
            }

            double raw = melWave + bassWave + arpWave + drum;
            lp += 0.42 * (raw - lp);
            writeSample16(battleBgmData, i, lp * 0.88);
        }
    }

    /**
     * Symphonic Orchestra + Heavy Metal Final Boss Theme (D Phrygian Dominant / D Harmonic Minor, ~152 BPM):
     * - Distorted palm-muted guitar & sub-bass power-chord chugs (Math.tanh overdrive + cabinet LP)
     * - Rapid 16th-note double-kick percussion + punchy snare & crash cymbals
     * - Dramatic orchestral string leads + sustained brass synth chords
     */
    private static void generateFinalBossMetalBgm() {
        double bpm = 152.0;
        int beats = 32; // 8 bars of 4/4
        double beatDur = 60.0 / bpm;
        double duration = beats * beatDur;
        int totalSamples = (int) (duration * SAMPLE_RATE);
        finalBossMetalBgmData = new byte[totalSamples * 2];

        double A1 = 55.00, Bb1 = 58.27, C2 = 65.41, D2 = 73.42, Eb2 = 77.78, F2 = 87.31, G2 = 98.00;
        double D3 = 146.83, Eb3 = 155.56, Fs3 = 185.00, G3 = 196.00, A3 = 220.00, Bb3 = 233.08, Cs4 = 277.18;
        double D4 = 293.66, Eb4 = 311.13, F4 = 349.23, Fs4 = 369.99, G4 = 392.00, A4 = 440.00, Bb4 = 466.16, C5 = 523.25, D5 = 587.33;

        // Heavy palm-muted riff roots per beat (bar of D -> Eb -> C/Bb -> A)
        double[] riffRoots = {
                D2, D2, D2, F2,    Eb2, Eb2, D2, Bb1,
                D2, D2, F2, G2,    Eb2, D2, A1, A1,
                D2, D2, G2, F2,    Eb2, Eb2, C2, Bb1,
                G2, Bb1, A1, A1,   D2, Eb2, A1, D2
        };

        // Dramatic Symphonic String & Brass lead melody
        double[] orchLead = {
                D5, D5, Eb4*2, D5,   C5, Bb4, A4, G4,
                Fs4*2, A4, D5, 0,    Eb4*2, D5, Cs4*2, A4,
                D5, C5, Bb4, A4,     G4, Bb4, A4, F4,
                Eb4, G4, Fs4, A4,    D5, 0, Cs4*2, D5
        };

        // Sustained brass chord triads (changes every 2 beats)
        double[][] brassChords = {
                {D3, A3, D4},   {F3OrDefault(D3), A3, D4},  {Eb3, G3, Bb3},  {D3, Bb3, D4},
                {D3, Fs3, A3},  {G3, Bb3, D4},             {Eb3, G3, Bb3},  {A3, Cs4, EOrA(A3)},
                {D3, A3, D4},   {G3, Bb3, D4},             {Eb3, Bb3, Eb4}, {Bb3, D4, F4},
                {G3, Bb3, D4},  {A3, Cs4, D4},             {D3, Fs3, A3},   {D3, A3, D4}
        };

        // Syncopated 16th-note metal palm-mute rhythm pattern (1 = chug strike, 0 = mute tail)
        int[] chugMask = { 1, 0, 1, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 1, 0 };

        int samplesPerBeat = (int) (beatDur * SAMPLE_RATE);
        Random r = new Random(6661);
        double gtrPhase = 0, gtrFifthPhase = 0, subPhase = 0;
        double strPhaseA = 0, strPhaseB = 0;
        double brPhase1 = 0, brPhase2 = 0, brPhase3 = 0;
        double kickPhase = 0;
        double cabLp = 0, mixLp = 0;

        for (int i = 0; i < totalSamples; i++) {
            int beatIdx = Math.min(beats - 1, i / samplesPerBeat);
            double beatFrac = (double) (i % samplesPerBeat) / samplesPerBeat;
            double tSec = (double) i / SAMPLE_RATE;

            // 1. Heavy Distorted Metal Guitar & Bass Chug (16th-note subdivisions)
            int sub16 = Math.min(15, (int) (beatFrac * 4.0) + (beatIdx % 4) * 4);
            double sixteenthFrac = (beatFrac * 4.0) - (int) (beatFrac * 4.0);
            double rootF = riffRoots[beatIdx];
            gtrPhase += 2.0 * Math.PI * rootF / SAMPLE_RATE;
            gtrFifthPhase += 2.0 * Math.PI * (rootF * 1.498) / SAMPLE_RATE;
            subPhase += 2.0 * Math.PI * (rootF * 0.5) / SAMPLE_RATE;

            double gtrSaw = 2.0 * ((gtrPhase / (2.0 * Math.PI)) % 1.0) - 1.0;
            double gtrFifthSaw = 2.0 * ((gtrFifthPhase / (2.0 * Math.PI)) % 1.0) - 1.0;
            double drive = Math.tanh((gtrSaw * 0.65 + gtrFifthSaw * 0.50) * 3.8);
            cabLp += 0.32 * (drive - cabLp);

            double palmEnv = (chugMask[sub16] == 1)
                    ? Math.exp(-sixteenthFrac * 3.8) * Math.min(1.0, sixteenthFrac / 0.02)
                    : Math.exp(-sixteenthFrac * 8.5) * 0.45;
            double metalGtr = cabLp * palmEnv * 0.42 + Math.sin(subPhase) * Math.min(1.0, palmEnv + 0.35) * 0.24;

            // 2. Dramatic Symphonic Orchestral Strings (detuned dual sawtooth + vibrato)
            double strWave = 0;
            double leadF = orchLead[beatIdx];
            if (leadF > 0) {
                double vib = 1.0 + 0.005 * Math.sin(2.0 * Math.PI * 5.8 * tSec);
                strPhaseA += 2.0 * Math.PI * (leadF * vib * 0.996) / SAMPLE_RATE;
                strPhaseB += 2.0 * Math.PI * (leadF * vib * 1.004) / SAMPLE_RATE;
                double sawA = 2.0 * ((strPhaseA / (2.0 * Math.PI)) % 1.0) - 1.0;
                double sawB = 2.0 * ((strPhaseB / (2.0 * Math.PI)) % 1.0) - 1.0;
                double strEnv = Math.min(1.0, beatFrac / 0.09) * (1.0 - beatFrac * 0.25);
                strWave = (sawA + sawB) * 0.5 * strEnv * 0.22;
            }

            // 3. Sustained Orchestral Brass Synth Chords
            double[] brChord = brassChords[(beatIdx / 2) % brassChords.length];
            brPhase1 += 2.0 * Math.PI * brChord[0] / SAMPLE_RATE;
            brPhase2 += 2.0 * Math.PI * brChord[1] / SAMPLE_RATE;
            brPhase3 += 2.0 * Math.PI * brChord[2] / SAMPLE_RATE;
            double brBarFrac = ((beatIdx % 2) + beatFrac) * 0.5;
            double brEnv = Math.min(1.0, brBarFrac / 0.08) * (0.75 + 0.25 * Math.cos(brBarFrac * Math.PI));
            double brass = (Math.tanh(Math.sin(brPhase1) * 1.8) + Math.tanh(Math.sin(brPhase2) * 1.6)
                    + Math.tanh(Math.sin(brPhase3) * 1.6)) * 0.11 * brEnv;

            // 4. Rapid Double-Kick Percussion + Punchy Snare + Cymbal Crash
            double drums = 0;
            // Double-kick 16th bursts on beat 0 & beat 2, plus relentless pulse
            double kickF = 98.0 * Math.exp(-sixteenthFrac * 18.0) + 42.0;
            kickPhase += 2.0 * Math.PI * kickF / SAMPLE_RATE;
            double kickPunch = Math.sin(kickPhase) * Math.exp(-sixteenthFrac * 11.0) * 0.36;
            boolean doubleKickSlot = (beatIdx % 2 == 0) || (sixteenthFrac < 0.5 && (beatIdx % 4 == 3));
            if (doubleKickSlot) {
                drums += kickPunch;
            }
            // Heavy Snare on backbeats 1 & 3
            if (beatIdx % 2 == 1 && beatFrac < 0.24) {
                double snEnv = Math.exp(-beatFrac * 15.0);
                double snTone = Math.sin(2.0 * Math.PI * 195.0 * tSec) * 0.45;
                double snNoise = (r.nextDouble() * 2 - 1) * 0.85;
                drums += (snTone + snNoise) * snEnv * 0.26;
            }
            // Bar downbeat crash shimmer & crisp 8th hi-hat
            if (beatIdx % 4 == 0 && beatFrac < 0.45) {
                drums += (r.nextDouble() * 2 - 1) * Math.exp(-beatFrac * 5.0) * 0.14;
            } else if ((beatFrac * 2.0) % 1.0 < 0.14) {
                drums += (r.nextDouble() * 2 - 1) * Math.exp(-((beatFrac * 2.0) % 1.0) * 32.0) * 0.07;
            }

            double raw = metalGtr + strWave + brass + drums;
            mixLp += 0.55 * (raw - mixLp);
            writeSample16(finalBossMetalBgmData, i, Math.tanh(mixLp * 1.05));
        }
    }

    private static double F3OrDefault(double base) { return 174.61; }
    private static double EOrA(double a) { return 164.81; }

    /**
     * Calm, ambient exploration theme played once combat waves are cleared.
     */
    private static void generateAmbientBgm() {
        double bpm = 82.0;
        int beats = 24;
        double beatDur = 60.0 / bpm;
        double duration = beats * beatDur;
        int totalSamples = (int) (duration * SAMPLE_RATE);
        ambientBgmData = new byte[totalSamples * 2];

        double[] notes = {
                293.66, 440.00, 329.63, 392.00, 349.23, 293.66,
                261.63, 392.00, 329.63, 440.00, 349.23, 329.63,
                293.66, 523.25, 440.00, 392.00, 349.23, 329.63,
                261.63, 349.23, 329.63, 293.66, 220.00, 293.66
        };
        double[] droneRoots = { 146.83, 130.81, 116.54, 130.81 };

        int samplesPerBeat = (int) (beatDur * SAMPLE_RATE);
        double chimePhase = 0, dronePhase = 0, lp = 0;

        for (int i = 0; i < totalSamples; i++) {
            int beatIdx = Math.min(beats - 1, i / samplesPerBeat);
            double beatFrac = (double) (i % samplesPerBeat) / samplesPerBeat;
            double tSec = (double) i / SAMPLE_RATE;

            double nf = notes[beatIdx];
            chimePhase += 2.0 * Math.PI * nf / SAMPLE_RATE;
            double harpEnv = Math.exp(-beatFrac * 3.8) * Math.min(1.0, beatFrac / 0.015);
            double harp = (Math.sin(chimePhase) + 0.25 * Math.sin(chimePhase * 2.0)) * harpEnv * 0.22;

            double df = droneRoots[(beatIdx / 6) % droneRoots.length];
            dronePhase += 2.0 * Math.PI * df / SAMPLE_RATE;
            double swell = 0.72 + 0.28 * Math.sin(2.0 * Math.PI * tSec / duration * 2.0);
            double drone = (Math.sin(dronePhase) * 0.65 + Math.sin(dronePhase * 1.5) * 0.18) * swell * 0.18;

            double raw = harp + drone;
            lp += 0.28 * (raw - lp);
            writeSample16(ambientBgmData, i, lp * 0.80);
        }
    }

    private static byte[] synthParryClang(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(1901);
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double env = Math.exp(-t * 14.0);
            double punch = Math.sin(2.0 * Math.PI * 115.0 * t) * Math.exp(-t * 28.0) * 0.45;
            double steel = (Math.sin(2.0 * Math.PI * 1180.0 * t)
                    + 0.75 * Math.sin(2.0 * Math.PI * 1790.0 * t)
                    + 0.50 * Math.sin(2.0 * Math.PI * 2640.0 * t)) * 0.34;
            double transientNoise = (t < 0.018) ? (r.nextDouble() * 2 - 1) * 0.75 : 0.0;
            double wave = punch + steel * env + transientNoise;
            int val = (int) (128 + 115 * wave);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthGarandPing(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(1941);
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double attack = Math.min(1.0, t / 0.0025);
            double ring1 = Math.sin(2.0 * Math.PI * 2095.0 * t) * Math.exp(-t * 4.2);
            double ring2 = Math.sin(2.0 * Math.PI * 2790.0 * t) * Math.exp(-t * 5.8) * 0.65;
            double ring3 = Math.sin(2.0 * Math.PI * 3945.0 * t) * Math.exp(-t * 8.5) * 0.45;
            double ring4 = Math.sin(2.0 * Math.PI * 5215.0 * t) * Math.exp(-t * 12.0) * 0.25;
            double click = (t < 0.009) ? (r.nextDouble() * 2 - 1) * Math.exp(-t * 240.0) * 0.7 : 0.0;
            double wave = attack * (0.48 * (ring1 + ring2 + ring3 + ring4) + click);
            int val = (int) (128 + 122 * wave);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthMechanicalClick(double duration, double f1, double f2) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(303);
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double env = Math.exp(-t * 36.0);
            double f = (t < duration * 0.45) ? f1 : f2;
            double sq = Math.sin(2.0 * Math.PI * f * t) >= 0 ? 0.55 : -0.55;
            double noise = (r.nextDouble() * 2 - 1) * 0.45;
            int val = (int) (128 + 95 * (sq + noise) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthReloadLock(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(404);
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double pulse1 = (t < 0.04) ? Math.exp(-t * 65.0) * (r.nextDouble() * 2 - 1) * 0.65 : 0.0;
            double pulse2 = (t >= 0.055)
                    ? Math.exp(-(t - 0.055) * 32.0)
                    * (Math.sin(2.0 * Math.PI * 840.0 * t) * 0.6 + (r.nextDouble() * 2 - 1) * 0.4)
                    : 0.0;
            int val = (int) (128 + 108 * (pulse1 + pulse2));
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthShotgunBlast(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(1200);
        double lp = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double env = Math.exp(-norm * 7.5);
            double noise = r.nextDouble() * 2 - 1;
            lp += (0.35 - 0.25 * norm) * (noise - lp);
            double boom = Math.sin(2.0 * Math.PI * (95.0 - 62.0 * norm) * t) * Math.exp(-norm * 10.0) * 0.75;
            int val = (int) (128 + 122 * (lp * 1.15 + boom) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthRifleShot(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(1903);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double env = Math.exp(-norm * 10.5);
            phase += 2.0 * Math.PI * (340.0 * Math.exp(-norm * 8.0) + 55.0) / SAMPLE_RATE;
            double crack = (norm < 0.14) ? (r.nextDouble() * 2 - 1) * 0.95 : (r.nextDouble() * 2 - 1) * 0.35;
            double body = Math.sin(phase) * 0.65;
            int val = (int) (128 + 120 * (crack + body) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthHolyShield(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double env = Math.min(1.0, t / 0.03) * Math.exp(-t * 4.5);
            double wave = 0.42 * Math.sin(2.0 * Math.PI * 523.25 * t)
                    + 0.34 * Math.sin(2.0 * Math.PI * 783.99 * t)
                    + 0.24 * Math.sin(2.0 * Math.PI * 1046.50 * t);
            int val = (int) (128 + 102 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthArcaneBurst(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(717);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double freq = (norm < 0.22) ? (110.0 + norm * 1600.0) : (480.0 * Math.exp(-(norm - 0.22) * 3.5) + 60.0);
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.exp(-norm * 4.5);
            double shimmer = Math.sin(2.0 * Math.PI * 880.0 * t) * 0.28 + (r.nextDouble() * 2 - 1) * 0.22;
            int val = (int) (128 + 112 * (Math.sin(phase) * 0.65 + shimmer) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthWaveSpawn(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double freq = 140.0 + 200.0 * norm;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.sin(Math.PI * norm);
            double saw = 2.0 * ((phase / (2.0 * Math.PI)) % 1.0) - 1.0;
            int val = (int) (128 + 95 * (0.55 * saw + 0.45 * Math.sin(phase)) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthSteamBurst(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(515);
        double lp = 0;
        for (int i = 0; i < samples; i++) {
            double norm = (double) i / samples;
            double env = Math.sin(Math.min(1.0, norm / 0.12) * Math.PI * 0.5) * Math.exp(-norm * 3.6);
            double noise = r.nextDouble() * 2 - 1;
            lp += 0.48 * (noise - lp);
            double hiss = (noise - lp * 0.55);
            int val = (int) (128 + 102 * hiss * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    private static byte[] synthDoorUnlock(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(707);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double latch = (norm < 0.18) ? Math.sin(2.0 * Math.PI * 620.0 * t) * Math.exp(-norm * 18.0) * 0.7 : 0.0;
            phase += 2.0 * Math.PI * (64.0 - 18.0 * norm) / SAMPLE_RATE;
            double rumble = (Math.sin(phase) * 0.65 + (r.nextDouble() * 2 - 1) * 0.35) * Math.sin(Math.PI * norm);
            int val = (int) (128 + 108 * (latch + rumble * 0.75));
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Procedural rising arcane channeling hum/charge pulse for the Scholar. */
    private static byte[] synthArcaneCharge(double duration, double fStart, double fEnd, double intensity) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        double phase = 0;
        double harmPhase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double freq = fStart + (fEnd - fStart) * norm;
            double vibrato = 1.0 + 0.025 * Math.sin(2.0 * Math.PI * 18.0 * t);
            phase += 2.0 * Math.PI * (freq * vibrato) / SAMPLE_RATE;
            harmPhase += 2.0 * Math.PI * (freq * 1.502) / SAMPLE_RATE;
            double env = Math.sin(Math.PI * norm) * intensity;
            double wave = 0.58 * Math.sin(phase) + 0.28 * Math.sin(harmPhase) + 0.14 * Math.sin(phase * 2.0);
            int val = (int) (128 + 92 * wave * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Crisp procedural arcane impact/zap SFX when Scholar beam, shockwave, or bolts hit enemies. */
    private static byte[] synthArcaneZap(double duration) {
        int samples = (int) (duration * SAMPLE_RATE);
        byte[] b = new byte[samples];
        Random r = new Random(909);
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / duration;
            double freq = 1480.0 * Math.exp(-norm * 4.8) + 210.0;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.min(1.0, norm / 0.03) * Math.exp(-norm * 6.5);
            double crackle = (r.nextDouble() * 2 - 1) * (norm < 0.25 ? 0.55 : 0.18);
            double zap = Math.tanh((Math.sin(phase) * 0.72 + Math.sin(phase * 2.0) * 0.35) * 1.8);
            int val = (int) (128 + 114 * (zap * 0.75 + crackle * 0.45) * env);
            b[i] = (byte) Math.max(0, Math.min(255, val));
        }
        return b;
    }

    /** Stage 3 – Oakhaven in Ashes: Brooding Dorian ash-wind strings, mournful lute & war-drum pulse (108 BPM). */
    private static byte[] generateStage3RuinsBgm() {
        double bpm = 108.0;
        int beats = 24;
        double beatDur = 60.0 / bpm;
        int totalSamples = (int) (beats * beatDur * SAMPLE_RATE);
        byte[] data = new byte[totalSamples * 2];
        double[] melody = {
                293.66, 329.63, 349.23, 440.00, 392.00, 349.23,
                329.63, 293.66, 261.63, 293.66, 0,      220.00,
                349.23, 392.00, 440.00, 493.88, 440.00, 392.00,
                349.23, 329.63, 293.66, 261.63, 293.66, 0
        };
        double[] bass = {146.83, 130.81, 116.54, 130.81};
        int spb = (int) (beatDur * SAMPLE_RATE);
        double mp = 0, bp = 0, lp = 0;
        for (int i = 0; i < totalSamples; i++) {
            int beat = Math.min(beats - 1, i / spb);
            double bf = (double) (i % spb) / spb;
            double f = melody[beat];
            double mel = 0;
            if (f > 0) {
                mp += 2.0 * Math.PI * f / SAMPLE_RATE;
                double saw = 2.0 * ((mp / (2.0 * Math.PI)) % 1.0) - 1.0;
                mel = (0.62 * Math.sin(mp) + 0.38 * saw) * Math.min(1.0, bf / 0.08) * Math.exp(-bf * 2.2) * 0.25;
            }
            double bfHz = bass[(beat / 6) % bass.length];
            bp += 2.0 * Math.PI * bfHz / SAMPLE_RATE;
            double drum = (beat % 2 == 0 && bf < 0.18) ? Math.sin(2.0 * Math.PI * (78.0 * Math.exp(-bf * 16.0) + 38.0) * (bf * beatDur)) * Math.exp(-bf * 14.0) * 0.26 : 0;
            double raw = mel + Math.sin(bp) * 0.22 + drum;
            lp += 0.32 * (raw - lp);
            writeSample16(data, i, lp * 0.88);
        }
        return data;
    }

    /** Stage 5 – Brass Foundry: Industrial anvil percussion, driving brass bass & clockwork arpeggio (126 BPM). */
    private static byte[] generateStage5FoundryBgm() {
        double bpm = 126.0;
        int beats = 24;
        double beatDur = 60.0 / bpm;
        int totalSamples = (int) (beats * beatDur * SAMPLE_RATE);
        byte[] data = new byte[totalSamples * 2];
        double[] arp = {196.00, 233.08, 293.66, 349.23, 293.66, 233.08};
        double[] roots = {98.00, 98.00, 87.31, 110.00};
        int spb = (int) (beatDur * SAMPLE_RATE);
        double ap = 0, bp = 0, lp = 0;
        for (int i = 0; i < totalSamples; i++) {
            int beat = Math.min(beats - 1, i / spb);
            double bf = (double) (i % spb) / spb;
            int sub = (int) (bf * 2.0);
            double sf = bf * 2.0 - sub;
            double af = arp[(beat * 2 + sub) % arp.length];
            ap += 2.0 * Math.PI * af / SAMPLE_RATE;
            double sq = Math.sin(ap) >= 0 ? 0.55 : -0.55;
            double clock = (sq * 0.5 + Math.sin(ap) * 0.5) * Math.exp(-sf * 6.0) * 0.22;
            double rf = roots[(beat / 6) % roots.length];
            bp += 2.0 * Math.PI * rf / SAMPLE_RATE;
            double brass = Math.tanh(Math.sin(bp) * 2.2) * 0.26;
            double anvil = (beat % 2 == 1 && bf < 0.14)
                    ? (Math.sin(2.0 * Math.PI * 1020.0 * bf * beatDur) + 0.6 * Math.sin(2.0 * Math.PI * 1580.0 * bf * beatDur)) * Math.exp(-bf * 26.0) * 0.22
                    : 0;
            double raw = clock + brass + anvil;
            lp += 0.42 * (raw - lp);
            writeSample16(data, i, lp * 0.90);
        }
        return data;
    }

    /** Stage 6 – Scalding Cisterns: Echoing subterranean harp, surging steam pulse & deep bass (112 BPM). */
    private static byte[] generateStage6CisternsBgm() {
        double bpm = 112.0;
        int beats = 24;
        double beatDur = 60.0 / bpm;
        int totalSamples = (int) (beats * beatDur * SAMPLE_RATE);
        byte[] data = new byte[totalSamples * 2];
        double[] notes = {
                261.63, 311.13, 392.00, 466.16, 392.00, 311.13,
                233.08, 311.13, 349.23, 466.16, 349.23, 311.13
        };
        double[] bass = {130.81, 116.54, 103.83, 116.54};
        int spb = (int) (beatDur * SAMPLE_RATE);
        double hp = 0, bp = 0, lp = 0;
        for (int i = 0; i < totalSamples; i++) {
            int beat = Math.min(beats - 1, i / spb);
            double bf = (double) (i % spb) / spb;
            double tSec = (double) i / SAMPLE_RATE;
            double nf = notes[beat % notes.length];
            hp += 2.0 * Math.PI * nf / SAMPLE_RATE;
            double harp = (Math.sin(hp) + 0.28 * Math.sin(hp * 2.0)) * Math.exp(-bf * 4.2) * 0.25;
            double rf = bass[(beat / 6) % bass.length];
            bp += 2.0 * Math.PI * rf / SAMPLE_RATE;
            double swell = 0.65 + 0.35 * Math.sin(2.0 * Math.PI * 0.35 * tSec);
            double sub = (Math.sin(bp) * 0.72 + Math.sin(bp * 1.5) * 0.22) * swell * 0.24;
            double raw = harp + sub;
            lp += 0.26 * (raw - lp);
            writeSample16(data, i, lp * 0.88);
        }
        return data;
    }

    /** Stage 8 – Inner Citadel: Solemn Gothic cathedral pipe organ + fifths choir + march drum (120 BPM). */
    private static byte[] generateStage8CitadelBgm() {
        double bpm = 120.0;
        int beats = 32;
        double beatDur = 60.0 / bpm;
        int totalSamples = (int) (beats * beatDur * SAMPLE_RATE);
        byte[] data = new byte[totalSamples * 2];
        double[][] chords = {
                {146.83, 220.00, 293.66, 349.23}, // Dm
                {130.81, 196.00, 261.63, 311.13}, // Cm
                {116.54, 174.61, 233.08, 293.66}, // Bb
                {110.00, 164.81, 220.00, 277.18}  // A
        };
        int spb = (int) (beatDur * SAMPLE_RATE);
        double[] p = new double[4];
        double lp = 0;
        for (int i = 0; i < totalSamples; i++) {
            int beat = Math.min(beats - 1, i / spb);
            double bf = (double) (i % spb) / spb;
            double[] ch = chords[(beat / 8) % chords.length];
            double organ = 0;
            for (int k = 0; k < 4; k++) {
                p[k] += 2.0 * Math.PI * ch[k] / SAMPLE_RATE;
                organ += (Math.sin(p[k]) + 0.35 * Math.sin(p[k] * 2.0) + 0.15 * Math.sin(p[k] * 3.0)) * 0.085;
            }
            double march = (bf < 0.20 && (beat % 2 == 0))
                    ? Math.sin(2.0 * Math.PI * (72.0 * Math.exp(-bf * 14.0) + 34.0) * (bf * beatDur)) * Math.exp(-bf * 11.0) * 0.28
                    : 0;
            double raw = organ + march;
            lp += 0.35 * (raw - lp);
            writeSample16(data, i, Math.tanh(lp * 1.1));
        }
        return data;
    }

    private static void writeSample16(byte[] buf, int sampleIndex, double value) {
        double clamped = Math.max(-0.98, Math.min(0.98, value));
        short s = (short) Math.round(clamped * 32767.0);
        int idx = sampleIndex * 2;
        buf[idx] = (byte) (s & 0xFF);
        buf[idx + 1] = (byte) ((s >> 8) & 0xFF);
    }
}
