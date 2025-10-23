package helpers

import Material
import Program
import Texture2D
import WebGL2RenderingContext
import vision.gears.webglmath.Vec3

class MaterialStorage(val gl: WebGL2RenderingContext,val shaderStorage: ShaderStorage) {

    val buildingMaterial by lazy { Material(Program(gl,shaderStorage.vsTransform,shaderStorage.fsTexturedPhong)).apply {
        this["colorTexture"]?.set(Texture2D(gl,"media/building.jpeg"))
        this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
        this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
        this["shininess"]?.set(100f)
    } }

    val treeMaterial by lazy { Material(Program(gl,shaderStorage.vsTransform,shaderStorage.fsTexturedPhong)).apply {
        this["colorTexture"]?.set(Texture2D(gl,"media/json/tree.png"))
        this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
        this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
        this["shininess"]?.set(100f)
    } }

}