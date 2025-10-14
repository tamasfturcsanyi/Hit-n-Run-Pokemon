#version 300 es
precision highp float;

in vec2 texCoord;
out vec4 fragmentColor;

uniform struct {
    sampler2D newFrame;
	sampler2D oldFrame;
	float weight;
} mesh;

void main(void) {
    vec4 newColor = texture(mesh.newFrame, texCoord);
    vec4 oldColor = texture(mesh.oldFrame, texCoord);

	fragmentColor = (newColor + oldColor * 9.0) / 10.0;
	//fragmentColor = vec4(newColor.x + oldColor.x,newColor.y + oldColor.y,newColor.z + oldColor.z,2.0) / 2.0;
}
