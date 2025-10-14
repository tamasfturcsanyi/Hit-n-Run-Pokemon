#version 300 es
precision highp float;

out vec4 fragmentColor;

in vec4 rayDir;
in vec2 texCoord;

uniform struct {
    sampler2D minP;
    sampler2D maxP;
} material;

void main(void) {
   float x = texCoord.x;
   float y = texCoord.y;

   vec4 top = texture(material.minP, vec2(x , y-1.0/512.0));
   vec4 center = texture(material.minP, vec2(x , y));
   vec4 bottom = texture(material.minP, vec2(x , y+1.0/512.0));

   vec4 minF = vec4(
        min( min(top.x, center.x), bottom.x),
        min( min(top.y, center.y), bottom.y),
        min( min(top.z, center.z), bottom.z),
        1
   );

    top = texture(material.maxP, vec2(x , y-1.0/512.0));
    center = texture(material.maxP, vec2(x , y));
    bottom = texture(material.maxP, vec2(x , y+1.0/512.0));

    vec4 maxF = vec4(
        max( max(top.x, center.x), bottom.x),
        max( max(top.y, center.y), bottom.y),
        max( max(top.z, center.z), bottom.z),
        1
   );

  //fragmentColor = vec4(minF.x - maxF.x,minF.y - maxF.y,minF.z - maxF.z,1.0);
  fragmentColor = vec4(maxF.x - minF.x,maxF.y - minF.y,maxF.z - minF.z,1.0);
  //fragmentColor = vec4(1.0,0,0,1.0);
}
