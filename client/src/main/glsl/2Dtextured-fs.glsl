#version 300 es

precision highp float;

in vec4 tex;
out vec4 fragmentColor;

uniform struct {
	sampler2D colorTexture;
	float mirrored;
} material;


void main(void) {
    float x = tex.x;


    if(material.mirrored != 0.0){
        x = - x;
    }
  fragmentColor = texture(material.colorTexture, vec2(x, tex.y));
}
