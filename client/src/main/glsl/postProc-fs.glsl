#version 300 es
precision highp float;

out vec4 fragmentColor;
in vec4 rayDir;
in vec2 texCoord;

uniform struct {
    sampler2D rawTexture;
} material;

void main(void) {
   float x = texCoord.x * texCoord.x;
   float y = texCoord.y * texCoord.y;
    vec2 tex = vec2(x,y);

  fragmentColor = texture(material.rawTexture, tex);
  //fragmentColor = vec4(1.0,0,0,1.0);
}
