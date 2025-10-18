package gameObjects

import GameObject
import JsonLoader
import Material
import Mesh
import Program
import Shader
import Texture2D
import WebGL2RenderingContext
import org.khronos.webgl.WebGLRenderingContext
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI

class Car(gl: WebGL2RenderingContext) : GameObject(*makeBodyGeometries(gl).map { Mesh(makeCarMaterial(gl), it) }.toTypedArray()) {
    companion object{
        val jsonLoader = JsonLoader()

        const val wheelOffsetX = 7f
        const val wheelOffsetY = -3f
        const val wheelOffsetZFront = 14f
        const val wheelOffsetZBack = -11f

        private fun makeBodyGeometries(gl:WebGL2RenderingContext) = jsonLoader.loadGeometries(gl, "media/json/chevy/chassis.json")
        private fun makeWheelGeometries(gl:WebGL2RenderingContext) = jsonLoader.loadGeometries(gl,"media/json/chevy/wheel.json")

        private fun makeCarMaterial(gl: WebGL2RenderingContext): Material {

            val fsTexturedPhong = Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured_phong-fs.glsl")
            val vsTransform = Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "transform-vs.glsl")
            val texturedPhongProgram = Program(gl,vsTransform,fsTexturedPhong)

            val carMaterial = Material(texturedPhongProgram).apply {
                this["colorTexture"]?.set(Texture2D(gl,"media/json/chevy/chevy.png"))
                this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
                this["ks"]?.set(Vec3(0.1f, .1f, 0.1f))
                this["shininess"]?.set(50f)
            }

            return carMaterial
        }

    }

    val material:Material = makeCarMaterial(gl)
    //val body:GameObject = GameObject(*makeBodyGeometries(gl).map { Mesh(makeCarMaterial(gl), it) }.toTypedArray())
    private val wheels:List<GameObject>
    init {
        val wheelGeometry = makeWheelGeometries(gl)

        wheels = arrayListOf(
            GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
                this.parent = this@Car
                position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
            },
            GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
                this.parent = this@Car
                position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
            },
            GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
                this.parent = this@Car
                position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
                roll = PI.toFloat()
            },
            GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
                this.parent = this@Car
                position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
                roll = PI.toFloat()
            }
        )
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        super.draw(*uniformProviders)

        wheels.forEach { it.draw(*uniformProviders) }
    }

    override fun update() {
        super.update()
        //body.update()
        wheels.forEach { it.update() }
    }
}