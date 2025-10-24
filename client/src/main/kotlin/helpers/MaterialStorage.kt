package helpers

import Material
import Program
import Texture2D
import WebGL2RenderingContext
import vision.gears.webglmath.Vec3

class MaterialStorage(val gl: WebGL2RenderingContext,shaderStorage: ShaderStorage) {

    private val texturedPhongProgram = Program(gl,shaderStorage.vsTransform,shaderStorage.fsTexturedPhong)

    private val phongProgram = Program(gl, shaderStorage.vsTransform,shaderStorage. fsPhong)
    val phongMaterial by lazy {
        Material(phongProgram).apply {
        this["kd"]?.set(Vec3(0.6f, 0.2f, 0.1f))
        this["ks"]?.set(Vec3(1f, 1f, 1f))
        this["shininess"]?.set(15f)
    }
    }

    val phongMaterial2 by lazy {
        Material(phongProgram).apply {
        this["kd"]?.set(Vec3(0.1f, 0.2f, 0.6f))
        this["ks"]?.set(Vec3(1f, 1f, 1f))
        this["shininess"]?.set(15f)
    }
    }


    val buildingMaterial by lazy { Material(texturedPhongProgram).apply {
        this["colorTexture"]?.set(Texture2D(gl,"media/building.jpeg"))
        this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
        this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
        this["shininess"]?.set(100f)
    } }

    val treeMaterial by lazy { Material(texturedPhongProgram).apply {
        this["colorTexture"]?.set(Texture2D(gl,"media/json/tree.png"))
        this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
        this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
        this["shininess"]?.set(100f)
    } }

    val carMaterial by lazy {  Material(texturedPhongProgram).apply {
        this["colorTexture"]?.set(Texture2D(gl,"media/json/chevy/chevy.png"))
        this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
        this["ks"]?.set(Vec3(0.1f, .1f, 0.1f))
        this["shininess"]?.set(50f)
    } }


    val pokeMaterial by lazy {
        Material(texturedPhongProgram).apply {
            this["colorTexture"]?.set(Texture2D(gl, "media/json/slowpoke/YadonDh.png"))
            this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
            this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
            this["shininess"]?.set(100f)
        }
    }

    val pokeEyeMaterial by lazy {
        Material(texturedPhongProgram).apply {
            this["colorTexture"]?.set(Texture2D(gl,"media/json/slowpoke/YadonEyeDh.png"))
            this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
            this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
            this["shininess"]?.set(100f)
        }
    }


}