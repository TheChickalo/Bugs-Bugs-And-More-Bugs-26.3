#version 330
#extension GL_ARB_separate_shader_objects : require

// Elsewhere portal screen effect: chromatic aberration, localised glitches, iridescent screen-edge
// leaks and the entry-transition tint. Runs after the world and vanilla post effects, before the
// HUD, and only on frames where RiftEffects reports something to draw. All values arrive smoothed.

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform RiftScreen {
    vec4 Strength;   // x chroma, y glitch burst amplitude, z edge shimmer, w entry transition
    vec4 Timing;     // x seconds, y glitch seed, z reduced motion (0/1), w glitch zone (proximity)
    vec4 Focus;      // xy nearest portal centre in screen uv, z its screen radius, w on screen (0/1)
    vec4 Pulse;      // x seconds since the impact pulse began (< 0: none), y impact frame on, z strength
    mat4 InverseViewProj;  // camera-relative world position from (uv, device depth)
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

float h12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vn(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(h12(i), h12(i + vec2(1.0, 0.0)), f.x), mix(h12(i + vec2(0.0, 1.0)), h12(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Distance in blocks from the camera to the surface seen at uv. Only the length is used, so a
// backend that flips screen y still gets the right answer.
float sceneDistance(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    float z = d;
    #else
    float z = d * 2.0 - 1.0;
    #endif
    vec4 p = InverseViewProj * vec4(uv * 2.0 - 1.0, z, 1.0);
    if (abs(p.w) < 1.0e-6) return 1.0e4;   // sky: infinitely far
    return min(length(p.xyz / p.w), 1.0e4);
}

void main() {
    vec2 uv = texCoord;
    float aspect = ScreenSize.x / max(ScreenSize.y, 1.0);
    float chroma = Strength.x;
    float glitch = Strength.y;
    float edgeStrength = Strength.z;
    float transition = Strength.w;
    float t = Timing.x;
    float seed = Timing.y;
    bool reducedMotion = Timing.z > 0.5;
    float glitchZone = Timing.w;
    vec2 focus = Focus.xy;
    float radius = Focus.z;
    float visible = Focus.w;

    // Where the portal is on screen. Distortion concentrates there, with a weak floor elsewhere.
    vec2 fromFocus = (uv - focus) * vec2(aspect, 1.0);
    float dist = length(fromFocus);
    float local = visible * (1.0 - smoothstep(radius * 0.8, radius * 2.2 + 0.15, dist));
    float mask = clamp(local + 0.25, 0.0, 1.0);

    // Slight geometric unsteadiness around the portal (none with reduced motion).
    vec2 warp = vec2(0.0);
    if (!reducedMotion) {
        warp = vec2(sin(uv.y * 55.0 + t * 1.7), cos(uv.x * 47.0 - t * 1.3)) * 0.0012 * chroma * local;
    }

    // Channels separate radially away from the portal: two images of reality slightly misaligned.
    vec2 dir = visible > 0.5 && dist > 1.0e-4
            ? (fromFocus / dist) / vec2(aspect, 1.0)
            : normalize(uv - 0.5 + vec2(1.0e-4));
    float amount = chroma * mask * 0.0065 + transition * 0.004;

    // Glitches: short bursts of misaligned strips and small offset fragments, only near the portal.
    vec2 offset = vec2(0.0);
    float struck = 0.0;
    if (glitch > 0.0 && local > 0.05) {
        float row = floor(uv.y * 90.0);
        if (h12(vec2(row, floor(seed * 997.0))) < 0.14 * glitch) {
            offset.x = (h12(vec2(row, seed * 31.0)) - 0.5) * 0.03 * glitch;
            struck = 1.0;
        }
        vec2 cell = floor(uv * vec2(48.0 * aspect, 48.0));
        if (h12(cell + seed * 113.0) < 0.02 * glitch * local) {
            offset += (vec2(h12(cell + 3.0), h12(cell + 7.0)) - 0.5) * 0.02;
            struck = 1.0;
        }
    }

    vec2 suv = uv + warp + offset;
    float split = amount + struck * 0.004 * glitch;
    vec3 col;
    col.r = texture(InSampler, suv + dir * split).r;
    col.g = texture(InSampler, suv).g;
    col.b = texture(InSampler, suv - dir * split).b;
    // Struck strips pick up a faint cyan cast; never brighter overall.
    col = mix(col, col * vec3(0.82, 1.0, 1.06), struck * 0.5 * glitch);

    // Iridescent edge leaks, like light through damaged glass. The centre stays clear.
    if (edgeStrength > 0.001) {
        vec2 c = (uv - 0.5) * vec2(aspect, 1.0);
        float r = length(c) / length(vec2(aspect, 1.0) * 0.5);
        float edgeMask = smoothstep(0.55, 1.0, r);
        float tt = reducedMotion ? t * 0.15 : t;
        float n1 = vn(uv * vec2(3.0 * aspect, 3.0) + vec2(tt * 0.05, -tt * 0.03));
        float n2 = vn(uv * vec2(5.0 * aspect, 5.0) - vec2(tt * 0.04, tt * 0.02) + 7.0);
        float ang = atan(c.y, c.x);
        float streak = smoothstep(0.75, 1.0, sin(ang * 7.0 + n1 * 4.0 + tt * 0.1) * 0.5 + 0.5);
        vec3 leak = mix(vec3(0.30, 0.85, 0.90), vec3(0.55, 0.40, 0.85), n1);
        leak = mix(leak, vec3(0.70, 0.95, 0.75), smoothstep(0.7, 0.9, n2) * 0.6);
        col += leak * edgeMask * (0.35 * n1 + 0.65 * streak * n2) * edgeStrength * 0.10;

        // A few tiny stars near the edges, each fading in and out over half a second.
        vec2 px = floor(texCoord * ScreenSize / 3.0);
        float phase = tt * 2.0;
        if (h12(px + floor(phase)) > 0.99985 && edgeMask > 0.3) {
            col += vec3(0.80, 0.90, 1.0) * 0.45 * edgeStrength * sin(3.14159 * fract(phase));
        }
    }

    // Entering: the world tints toward the rift's palette at the edges. No flash.
    if (transition > 0.0) {
        float v = smoothstep(0.3, 1.2, length((uv - 0.5) * vec2(aspect, 1.0)));
        col = mix(col, col * vec3(0.75, 0.85, 1.0) + vec3(0.01, 0.03, 0.05), v * transition * 0.6);
    }

    // Impact pulse (while touching the portal): reality drains, a wavefront of white speckles and
    // outlines sweeps across the landscape, and the very start is one stark black-and-white frame.
    float age = Pulse.x;
    if (age >= 0.0) {
        float k = Pulse.z;
        float dist = sceneDistance(uv);
        float front = age * 22.0;                                   // blocks
        float band = 1.0 - smoothstep(0.0, 3.0, abs(dist - front));
        float wake = (1.0 - smoothstep(front - 6.0, front, dist)) * (1.0 - smoothstep(0.35, 0.9, age));

        // Reality drains almost to black, then recovers over the pulse.
        float lum = dot(col, vec3(0.299, 0.587, 0.114));
        float drain = (1.0 - smoothstep(0.2, 1.5, age)) * k;
        col = mix(col, vec3(lum * 0.15) + vec3(0.010, 0.012, 0.028), drain * 0.92);

        // Depth edges: block and mob silhouettes.
        vec2 o = 1.5 / ScreenSize;
        float dx = abs(sceneDistance(uv + vec2(o.x, 0.0)) - dist);
        float dy = abs(sceneDistance(uv + vec2(0.0, o.y)) - dist);
        float outline = smoothstep(0.06, 0.2, max(dx, dy) / max(dist, 1.0));

        // Chunky white speckles ride the wavefront and cling to surfaces (not the sky).
        vec2 cell = floor(texCoord * ScreenSize / 4.0);
        float n = h12(cell + floor(age * 12.0) * 7.31);
        float onSurface = dist < 9.0e3 ? 1.0 : 0.0;
        float speckle = step(1.0 - (0.30 * band + 0.06 * wake) * k * onSurface, n);
        col = mix(col, vec3(1.0), speckle * 0.92);

        // Outlines flash everywhere right after the impact, then only along the wavefront.
        float outlineFlash = 1.0 - smoothstep(0.07, 0.3, age);
        col = mix(col, vec3(1.0), outline * max(max(band, wake * 0.3), outlineFlash) * k);

        // Impact frame: one stark black-and-white frame. Near geometry and edges white, the rest black.
        if (Pulse.y > 0.5 && age < 0.07) {
            float near = 1.0 - smoothstep(1.5, 9.0, dist);
            float white = step(0.5, near + outline + lum * 0.25 * near);
            col = mix(col, vec3(white), k);
        }
    }

    fragColor = vec4(col, 1.0);
}
