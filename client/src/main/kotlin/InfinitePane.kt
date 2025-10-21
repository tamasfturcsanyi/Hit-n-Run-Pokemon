import org.khronos.webgl.Float32Array
import org.khronos.webgl.Uint16Array
import org.khronos.webgl.WebGLRenderingContext
import vision.gears.webglmath.Geometry
import vision.gears.webglmath.Vec4

class InfinitePane(val gl:WebGL2RenderingContext):Geometry() {

    val vertices = listOf(
        Vec4(0f,0f,0f,1f),
        Vec4(0f,0f,1f,0f),
        Vec4(1f,0f,-1f,0f),
        Vec4(-1f,0f,-1f,0f)
    )

    val vertexBuffer = gl.createBuffer()
    init{
        gl.bindBuffer(WebGLRenderingContext.ARRAY_BUFFER, vertexBuffer) //#ARRAY_BUFFER# OpenGL dictionary:; array buffer means vertex buffer #bind# OpenGL phraseology:; Binding means: select as current. Further operations on the same target affect the bound resource.
        gl.bufferData(
            WebGLRenderingContext.ARRAY_BUFFER,
            Float32Array( arrayOf<Float>(
                vertices[0].x,vertices[0].y,vertices[0].z,vertices[0].w,
                vertices[1].x,vertices[1].y,vertices[1].z,vertices[1].w,
                vertices[2].x,vertices[2].y,vertices[2].z,vertices[2].w,
                vertices[3].x,vertices[3].y,vertices[3].z,vertices[3].w,
                vertices[1].x,vertices[1].y,vertices[1].z,vertices[1].w
            )),
            WebGLRenderingContext.STATIC_DRAW)
    }

    val indexBuffer = gl.createBuffer()
    init{
        gl.bindBuffer(WebGLRenderingContext.ELEMENT_ARRAY_BUFFER, indexBuffer) //#ELEMENT_ARRAY_BUFFER# OpenGL dictionary:; element array buffer: index buffer
        gl.bufferData(
            WebGLRenderingContext.ELEMENT_ARRAY_BUFFER,
            Uint16Array( arrayOf<Short>(
                0, 1, 2, 3,4
            )),
            WebGLRenderingContext.STATIC_DRAW)
    }

    val inputLayout = gl.createVertexArray() //#VertexArray# OpenGL dictionary:; vertex array object (VAO) is input layout
    init{
        gl.bindVertexArray(inputLayout)

        gl.bindBuffer(WebGLRenderingContext.ARRAY_BUFFER, vertexBuffer)
        gl.enableVertexAttribArray(0)
        gl.vertexAttribPointer(0, //#0# this explains how attribute 0 can be found in the vertex buffer
            4, WebGLRenderingContext.FLOAT, //< four pieces of float
            false, //< do not normalize (make unit length)
            0, //< tightly packed
            0 //< data starts at array start
        )
        gl.bindVertexArray(null)
    }

    override fun draw() {

        gl.bindVertexArray(inputLayout)
        gl.bindBuffer(WebGLRenderingContext.ELEMENT_ARRAY_BUFFER, indexBuffer)

        gl.drawElements(WebGLRenderingContext.TRIANGLE_FAN, 5, WebGLRenderingContext.UNSIGNED_SHORT, 0) //#3# pipeline is all set up, draw three indices worth of geometry
    }

}