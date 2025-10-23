package helpers

import Shader
import WebGL2RenderingContext
import org.khronos.webgl.WebGLRenderingContext

class ShaderStorage(val gl: WebGL2RenderingContext) {
    val vsQuad by lazy { Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "quad-vs.glsl") }
    val fsBackground by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "background-fs.glsl") }

    val fsShow by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "show-fs.glsl") }

    val fsRoll by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "roll-fs.glsl") }
    val fsHorizontMinMax by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "minmax_horiz-fs.glsl") }
    val fsVerticMinMax by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "minmax_vertic-fs.glsl") }

    val vsTransform by lazy { Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "transform-vs.glsl") }
    val fsPhong by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "phong-fs.glsl") }

    val vsTrafo by lazy { Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "trafo-vs.glsl") }

    val fs2DTextured by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "2Dtextured-fs.glsl") }
    val fsTextured by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured-fs.glsl") }

    val fsEnvmapped by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "envmapped-fs.glsl") }

    val fsBlur by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER,"blur-fs.glsl") }

    val fsTexturedPhong by lazy { Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured_phong-fs.glsl") }

    val vsPane by lazy { Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "pane-vs.glsl") }
}