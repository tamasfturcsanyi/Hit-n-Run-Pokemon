#version 300 es
precision highp float;

out vec4 fragmentColor;
in vec4 rayDir;

uniform struct {
    sampler2D rawTexture
} material;

void main(void) {
  //fragmentColor = texture(material.rawTexture, rayDir.xyz);
  fragmentColor = vec4(1.0,0,0,1.0);
}
