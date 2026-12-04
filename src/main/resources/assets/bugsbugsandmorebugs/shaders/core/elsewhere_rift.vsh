#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:dynamictransforms.glsl>

// Position is camera-relative world space (block entities are translated by blockPos - camera
// before submission), so it is also the view ray from the eye to this vertex.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;     // portal-local coordinates, in blocks
layout(location = 2) in vec4 Color;   // packed per-portal parameters (see ElsewherePortalRenderer#pack)

layout(location = 0) out vec3 viewRay;
layout(location = 1) out vec2 portalUv;
layout(location = 2) out vec4 portalInfo;
layout(location = 3) out float sphericalVertexDistance;
layout(location = 4) out float cylindricalVertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewRay = Position;
    portalUv = UV0;
    portalInfo = Color;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
}
