#version 150

// Мод «Боря» (12.12): мягкий светящийся край контура вместо жёсткой полосы.
// Ванильный вариант складывал прозрачность пяти выборок (контур в 4–5 пикселей, край резкий).
// Тут — гауссово размытие по 21 точке (сигма 4 пикселя): цвет берём только у точек контура,
// прозрачность на втором проходе (по вертикали) поднимаем мягкой кривой 1 - e^(-14a):
// у самой линии ~0,75, в 4 пикселях ~0,5, в 8 пикселях ~0,1 — свечение тает, а не обрывается.

uniform sampler2D DiffuseSampler;
uniform vec2 BlurDir;

in vec2 texCoord;
in vec2 sampleStep;

out vec4 fragColor;

void main() {
    vec3 rgb = vec3(0.0);
    float a = 0.0;
    float w = 0.0;
    float sigma = 4.0;
    for (float i = -10.0; i <= 10.0; i += 1.0) {
        float k = exp(-(i * i) / (2.0 * sigma * sigma));
        vec4 s = texture(DiffuseSampler, texCoord + sampleStep * i);
        rgb += s.rgb * s.a * k;
        a += s.a * k;
        w += k;
    }
    vec3 colour = a > 0.0001 ? rgb / a : vec3(0.0);
    float alpha = a / w;
    if (BlurDir.y > 0.5) {
        colour = min(colour * 1.25, vec3(1.0));
        alpha = 1.0 - exp(-alpha * 14.0);
    }
    fragColor = vec4(colour, alpha);
}
