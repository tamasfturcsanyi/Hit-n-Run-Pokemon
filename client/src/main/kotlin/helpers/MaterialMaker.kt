package helpers

import Material
import Program
import Texture2D
import WebGL2RenderingContext
import org.khronos.webgl.WebGLRenderingContext
import vision.gears.webglmath.Vec3

object MaterialMaker {
    fun makeBuildingMaterial(gl:WebGL2RenderingContext): Material {
        val shaderMaker = ShaderMaker(gl)

        val texturedPhongProgram = Program(gl,shaderMaker.vsTransform,shaderMaker.fsTexturedPhong)

        val buildingMaterial = Material(texturedPhongProgram).apply {
            this["colorTexture"]?.set(Texture2D(gl,"media/building.jpeg"))
            this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
            this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
            this["shininess"]?.set(100f)
        }

        return buildingMaterial
    }

    fun makeTreeMaterial(gl: WebGL2RenderingContext): Material {
        val sm = ShaderMaker(gl)
        val texturedPhongProgram = Program(gl,sm.vsTransform,sm.fsTexturedPhong)

        val treeMaterial = Material(texturedPhongProgram).apply {
            this["colorTexture"]?.set(Texture2D(gl,"media/json/tree.png"))
            this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
            this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
            this["shininess"]?.set(100f)
        }

        return treeMaterial
    }

}