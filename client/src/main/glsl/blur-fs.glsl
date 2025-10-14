#version 300 es
precision highp float;

in vec2 texCoord;
out vec4 fragmentColor;

uniform struct {
    sampler2D newFrame;
	sampler2D oldFrame;
} mesh;

void main(void) {
    vec4 newColor = texture(mesh.newFrame, texCoord);
    vec4 oldColor = texture(mesh.oldFrame, texCoord);

	fragmentColor =
		(newColor + oldColor) / 2.0;
}
