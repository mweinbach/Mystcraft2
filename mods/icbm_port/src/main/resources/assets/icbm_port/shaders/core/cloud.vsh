#version 150

in vec3 Position;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Eye;
uniform float Scale;

out vec3 Ray;

void main() {
    // Interpolate a point on the far face of the volume. Keep even distant
    // exit faces inside the clip plane when the observer is inside the smoke.
    Ray = Position - Eye;
    gl_Position = ProjMat * ModelViewMat * vec4(Ray * Scale, 1.0);
    gl_Position.z = 0.0;
}
