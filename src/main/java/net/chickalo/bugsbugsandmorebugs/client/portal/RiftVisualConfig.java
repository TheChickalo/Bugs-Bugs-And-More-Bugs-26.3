package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Client-only visual settings for the Elsewhere portal, stored in
 * {@code config/bugsbugsandmorebugs-elsewhere-portal.properties} and editable in game with
 * {@code /elsewherefx}. Gameplay never reads these.
 */
@Environment(EnvType.CLIENT)
public final class RiftVisualConfig {
    /** Parallax rift surface. Off: the portal shows its plain animated texture. */
    public static boolean customRendering = true;
    public static boolean chromaticAberration = true;
    public static boolean glitches = true;
    public static boolean edgeShimmer = true;
    /** Star particle multiplier, 0 (none) to 2. */
    public static float particleDensity = 1.0F;
    /** Screen-effect strength multiplier, 0 to 1.5. */
    public static float intensity = 1.0F;
    /** Keeps the look, slows all motion, removes glitches, wobble and impact pulses. */
    public static boolean reducedMotion = false;
    /** While touching a portal: pulses that drain colour and sweep speckles and outlines outward. */
    public static boolean impactPulse = true;
    /** The single stark black-and-white frame at the start of each pulse. */
    public static boolean impactFrames = false;

    private static final String FILE = BugsBugsAndMoreBugs.MOD_ID + "-elsewhere-portal.properties";

    private RiftVisualConfig() {}

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE);
    }

    public static void load() {
        Path path = path();
        if (!Files.exists(path)) {
            save();
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(path)) {
            p.load(r);
        } catch (IOException e) {
            BugsBugsAndMoreBugs.LOGGER.warn("Could not read {}; using defaults", path, e);
            return;
        }
        customRendering = bool(p, "customRendering", customRendering);
        chromaticAberration = bool(p, "chromaticAberration", chromaticAberration);
        glitches = bool(p, "glitches", glitches);
        edgeShimmer = bool(p, "edgeShimmer", edgeShimmer);
        particleDensity = clamp(num(p, "particleDensity", particleDensity), 0.0F, 2.0F);
        intensity = clamp(num(p, "intensity", intensity), 0.0F, 1.5F);
        reducedMotion = bool(p, "reducedMotion", reducedMotion);
        impactPulse = bool(p, "impactPulse", impactPulse);
        impactFrames = bool(p, "impactFrames", impactFrames);
    }

    public static void save() {
        Properties p = new Properties();
        values().forEach(p::setProperty);
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path())) {
                p.store(w, "Elsewhere portal visuals (client only). Edit here or with /elsewherefx.");
            }
        } catch (IOException e) {
            BugsBugsAndMoreBugs.LOGGER.warn("Could not write {}", path(), e);
        }
    }

    public static Map<String, String> values() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("customRendering", Boolean.toString(customRendering));
        m.put("chromaticAberration", Boolean.toString(chromaticAberration));
        m.put("glitches", Boolean.toString(glitches));
        m.put("edgeShimmer", Boolean.toString(edgeShimmer));
        m.put("particleDensity", Float.toString(particleDensity));
        m.put("intensity", Float.toString(intensity));
        m.put("reducedMotion", Boolean.toString(reducedMotion));
        m.put("impactPulse", Boolean.toString(impactPulse));
        m.put("impactFrames", Boolean.toString(impactFrames));
        return m;
    }

    /** Sets one option by name; returns false for an unknown name or unparsable value. */
    public static boolean set(String key, String value) {
        try {
            switch (key) {
                case "customRendering" -> customRendering = parseBool(value);
                case "chromaticAberration" -> chromaticAberration = parseBool(value);
                case "glitches" -> glitches = parseBool(value);
                case "edgeShimmer" -> edgeShimmer = parseBool(value);
                case "particleDensity" -> particleDensity = clamp(Float.parseFloat(value), 0.0F, 2.0F);
                case "intensity" -> intensity = clamp(Float.parseFloat(value), 0.0F, 1.5F);
                case "reducedMotion" -> reducedMotion = parseBool(value);
                case "impactPulse" -> impactPulse = parseBool(value);
                case "impactFrames" -> impactFrames = parseBool(value);
                default -> {
                    return false;
                }
            }
        } catch (IllegalArgumentException e) {
            return false;
        }
        save();
        return true;
    }

    public static boolean pulseActive() {
        return impactPulse && !reducedMotion;
    }

    public static boolean glitchesActive() {
        return glitches && !reducedMotion;
    }

    private static boolean parseBool(String v) {
        if (v.equalsIgnoreCase("true") || v.equals("1") || v.equalsIgnoreCase("on")) return true;
        if (v.equalsIgnoreCase("false") || v.equals("0") || v.equalsIgnoreCase("off")) return false;
        throw new IllegalArgumentException(v);
    }

    private static boolean bool(Properties p, String k, boolean d) {
        String v = p.getProperty(k);
        if (v == null) return d;
        try {
            return parseBool(v.trim());
        } catch (IllegalArgumentException e) {
            return d;
        }
    }

    private static float num(Properties p, String k, float d) {
        try {
            return Float.parseFloat(p.getProperty(k, Float.toString(d)).trim());
        } catch (NumberFormatException e) {
            return d;
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Float.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
}
