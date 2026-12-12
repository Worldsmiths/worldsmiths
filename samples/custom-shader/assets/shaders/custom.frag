#ifdef GL_ES
precision mediump float;
#endif
varying vec3 v_normal;
uniform float u_pulse;
uniform vec3 u_glowColor;
void main() {
    float facing = abs(dot(normalize(v_normal), vec3(0.0, 0.0, 1.0)));
    float rim = 1.0 - facing;
    vec3 c = u_glowColor * (0.25 + 0.75 * u_pulse) * (0.35 + 0.65 * rim);
    gl_FragColor = vec4(c, 1.0);
}