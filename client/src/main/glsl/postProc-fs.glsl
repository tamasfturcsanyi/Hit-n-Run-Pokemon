#version 300 es
precision highp float;

out vec4 fragmentColor;
in vec4 rayDir;
in vec2 texCoord;

uniform struct {
    sampler2D rawTexture;
} material;

void main(void) {
   float x = texCoord.x - 0.5;
   float y = texCoord.y - 0.5;

    vec2 transformed = vec2(x,y);
    float distance = sqrt(x*x + y*y) * 30.0;
   x = cos(distance) * x - sin(distance) * y;
   y = sin(distance) * x + cos(distance) * y;
   vec2 tex = vec2(x + 0.5,y + 0.5);



  fragmentColor = texture(material.rawTexture, tex);
  //fragmentColor = vec4(1.0,0,0,1.0);
}
