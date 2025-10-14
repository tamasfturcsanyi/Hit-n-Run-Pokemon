#version 300 es
precision highp float;

layout(location = 0) out vec4 fragmentColor;
layout(location = 1) out vec4 fragmentColor1;

in vec4 rayDir;
in vec2 texCoord;

uniform struct {
    sampler2D rawTexture;
} material;

void main(void) {
   float x = texCoord.x;
   float y = texCoord.y;

   vec4 left = texture(material.rawTexture, vec2(x- 1.0/512.0 , y));
   vec4 center = texture(material.rawTexture, vec2(x , y));
   vec4 right = texture(material.rawTexture, vec2(x+1.0/512.0 , y));

   vec4 minP = vec4(
        min( min(left.x, center.x), right.x),
        min( min(left.y, center.y), right.y),
        min( min(left.z, center.z), right.z),
        1
   );
   //minP = vec4(1.0,0,0,1.0);
   //minP = center;

    vec4 maxP = vec4(
        max( max(left.x, center.x), right.x),
        max( max(left.y, center.y), right.y),
        max( max(left.z, center.z), right.z),
        1
   );
   //maxP = center;

  fragmentColor = minP;
  //fragmentColor = texture(material.rawTexture, texCoord);
  fragmentColor1 = maxP;
  //fragmentColor = vec4(1.0,0,0,1.0);
}
