#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <bugsbugsandmorebugs:elsewhere_rift.glsl>

layout(location = 0) in vec3 viewRay;
layout(location = 1) in vec2 portalUv;
layout(location = 2) in vec4 portalInfo;
layout(location = 3) in float sphericalVertexDistance;
layout(location = 4) in float cylindricalVertexDistance;

layout(location = 0) out vec4 fragColor;

void main() {
    int flags = int(portalInfo.r * 255.0 + 0.5);
    bool alongX = (flags & 128) == 0;
    bool reducedMotion = (flags & 64) != 0;
    float seed = portalInfo.g;
    float size = floor(portalInfo.b * 255.0 / 8.0 + 0.5);
    float energy = portalInfo.a;

    // Ray in portal space: x = along the opening, y = up, z = through it.
    vec3 ray = alongX ? viewRay : viewRay.zyx;

    // GameTime is the fraction of the current 24000-tick day; x1200 gives seconds.
    float t = GameTime * 1200.0 * (reducedMotion ? 0.2 : 1.0);

    vec3 col = rift_color(portalUv, ray, t, seed, max(size, 1.0), energy);
    fragColor = apply_fog(vec4(col, 1.0), sphericalVertexDistance, cylindricalVertexDistance,
                          FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
