// Elsewhere rift: procedural, camera-dependent parallax for the portal surface.
//
// Every layer lives on a virtual plane `depth` blocks behind the portal surface. For a fragment at
// portal-local position `uv` (blocks, origin at the opening's bottom-left corner) seen along `ray`
// (portal space: x = along the opening, y = up, z = into the portal), the layer is sampled where
// the ray meets its plane: uv + ray.xy / |ray.z| * depth. Near layers therefore slide noticeably as
// the camera moves, far layers barely move, and grazing angles reveal more of the near layers.
//
// All layers are snapped to a 16-pixels-per-block grid at their own depth, so the result stays
// pixel art at every distance. Only arithmetic and hashing: no textures, no derivatives, no loops
// longer than 3 iterations, and no backend-specific built-ins.

float rift_hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 rift_hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float rift_noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = rift_hash12(i);
    float b = rift_hash12(i + vec2(1.0, 0.0));
    float c = rift_hash12(i + vec2(0.0, 1.0));
    float d = rift_hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float rift_fbm(vec2 p) {
    float s = 0.0;
    float a = 0.5;
    for (int i = 0; i < 3; i++) {
        s += a * rift_noise(p);
        p = p * 2.03 + vec2(17.1, 9.2);
        a *= 0.5;
    }
    return s / 0.875;
}

vec2 rift_layer(vec2 uv, vec3 ray, float depth) {
    return uv + ray.xy / max(abs(ray.z), 0.18) * depth;
}

vec2 rift_pixel(vec2 q) {
    return (floor(q * 16.0) + 0.5) / 16.0;
}

// Posterise to four steps so wisps read as pixel-art bands, not gradients.
float rift_steps(float v) {
    return floor(v * 4.0 + 0.001) / 4.0;
}

// Sparse stars on a grid of `cell` blocks. Most are a single pixel; brighter ones get tapered
// four-pointed arms. Each twinkles on its own period.
vec3 rift_stars(vec2 q, float cell, float density, float t, float seed) {
    vec2 id = floor(q / cell);
    float h = rift_hash12(id + seed);
    if (h > density) return vec3(0.0);
    vec2 centre = (id + 0.25 + 0.5 * rift_hash22(id + seed + 3.1)) * cell;
    vec2 d = floor(q * 16.0) - floor(centre * 16.0);
    float bright = rift_hash12(id + seed + 1.3);
    float twinkle = 0.55 + 0.45 * sin(t * (0.5 + 1.5 * rift_hash12(id + seed + 7.7)) + h * 40.0);
    float core = (d.x == 0.0 && d.y == 0.0) ? 1.0 : 0.0;
    bool cross1 = (abs(d.x) == 1.0 && d.y == 0.0) || (d.x == 0.0 && abs(d.y) == 1.0);
    bool cross2 = (abs(d.x) == 2.0 && d.y == 0.0) || (d.x == 0.0 && abs(d.y) == 2.0);
    float arms = (bright > 0.72 && cross1 ? 0.45 : 0.0) + (bright > 0.9 && cross2 ? 0.18 : 0.0);
    float hue = rift_hash12(id + seed + 5.0);
    vec3 tint = hue < 0.5 ? vec3(0.88, 0.95, 1.0) : (hue < 0.78 ? vec3(0.62, 0.95, 0.95) : vec3(0.80, 0.70, 1.0));
    return tint * (core + arms) * twinkle;
}

// Thin luminous filaments: ridges of domain-warped noise, drifting.
float rift_wisp(vec2 q, vec2 drift, float t, float scale, float seed) {
    vec2 p = q * scale + drift * t + seed;
    vec2 warp = vec2(rift_fbm(p * 0.7 + t * 0.03), rift_fbm(p * 0.7 - t * 0.02 + 4.0));
    float n = rift_fbm(p + warp * 1.3);
    float ridge = 1.0 - abs(2.0 * n - 1.0);
    return smoothstep(0.90, 0.985, ridge);
}

// uv: portal-local surface position in blocks. ray: view ray in portal space (need not be unit).
// t: seconds. seed: per-portal offset. size: opening edge length in blocks.
// energy: 0..1 extra prominence (entry transition / proximity).
vec3 rift_color(vec2 uv, vec3 ray, float t, float seed, float size, float energy) {
    vec2 s = vec2(seed * 37.0, seed * 91.0);

    // Far nebula: effectively at infinity, so it barely moves with the camera.
    vec2 qb = rift_pixel(rift_layer(uv, ray, 40.0));
    float neb = rift_fbm(qb * 0.06 + vec2(t * 0.004, 0.0) + s);
    vec3 col = mix(vec3(0.010, 0.014, 0.040), vec3(0.040, 0.024, 0.090), smoothstep(0.50, 0.90, neb));
    col += vec3(0.0, 0.035, 0.045) * smoothstep(0.55, 0.9, rift_fbm(qb * 0.09 - vec2(0.0, t * 0.003) + s + 5.0));

    // Two star fields at different depths.
    col += rift_stars(rift_pixel(rift_layer(uv, ray, 14.0)), 0.75, 0.34, t, seed * 13.0) * 0.55;
    col += rift_stars(rift_pixel(rift_layer(uv, ray, 5.0)), 1.0, 0.26, t, seed * 13.0 + 11.0) * (0.75 + 0.25 * energy);

    // Violet current, mid depth.
    float wv = rift_steps(rift_wisp(rift_pixel(rift_layer(uv, ray, 2.2)), vec2(0.05, 0.02), t, 0.55, seed + 3.0));
    col += wv * vec3(0.30, 0.20, 0.60) * 0.45;
    // Cyan current, nearer.
    float wc = rift_steps(rift_wisp(rift_pixel(rift_layer(uv, ray, 0.9)), vec2(-0.04, 0.03), t, 0.8, seed + 7.0));
    col += wc * vec3(0.16, 0.58, 0.62) * 0.5;
    // Faint pale wisps just behind the surface; they come forward during the entry transition.
    float wn = rift_steps(rift_wisp(rift_pixel(rift_layer(uv, ray, 0.3)), vec2(0.02, -0.05), t, 1.1, seed + 13.0));
    col += wn * vec3(0.45, 0.85, 0.85) * (0.18 + 0.4 * energy);

    // Depth vignette: the opening darkens toward the frame and gets a faint teal rim right at it.
    vec2 e = min(uv, vec2(size) - uv);
    float edge = clamp(min(e.x, e.y) / 0.9, 0.0, 1.0);
    col *= mix(0.45, 1.0, edge);
    col += vec3(0.03, 0.14, 0.15) * (1.0 - smoothstep(0.0, 0.12, min(e.x, e.y))) * (0.6 + 0.4 * energy);

    return col;
}
