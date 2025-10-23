package gameObjects

import GameObject
import JsonLoader
import Material
import Mesh
import Program
import Shader
import Texture2D
import WebGL2RenderingContext
import helpers.GeometryMaker
import org.khronos.webgl.WebGLRenderingContext
import org.khronos.webgl.get
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import vision.gears.webglmath.Vec4
import kotlin.math.*

fun Mat4.print(){
    val m = storage
    println(""" 
        m00 : ${m[0]}, m01: ${m[4]}, m02: ${m[8]}, m03: ${m[12]},
        m10 : ${m[1]}, m11: ${m[5]}, m12: ${m[9]}, m13: ${m[13]},
        m20 : ${m[2]}, m21: ${m[6]}, m22: ${m[10]}, m23: ${m[14]},
        m30 : ${m[3]}, m31: ${m[7]}, m32: ${m[11]}, m33: ${m[15]}
    """.trimIndent())
}


private const val CAR_SPEED = 100.0f
private const val STEERING_SPEED = 0.5f

class  Car(gl: WebGL2RenderingContext) : GameObject() {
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

        private fun makeSphereGeometries(gl: WebGL2RenderingContext) = jsonLoader.loadGeometries(gl, "media/json/sphere.json")
    }

    val material:Material = makeCarMaterial(gl)
    val body:GameObject = GameObject(*makeBodyGeometries(gl).map { Mesh(makeCarMaterial(gl), it) }.toTypedArray()).apply { parent = this@Car }
    private val wheelGeometry = makeWheelGeometries(gl)
    private val sphereGeometry = makeSphereGeometries(gl)

    private val wheels:List<GameObject> = arrayListOf(
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
            roll = PI.toFloat()
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
            roll = PI.toFloat()
        }
    )

    private val rotationPointWheel = GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray())

    private val orbs:List<GameObject> = List(10) { _ -> GameObject(*sphereGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
        this.parent = this@Car
    } }

    var drivingWheel = 0f
    var velocity = 0f
    var wheelsTurned = false

    val autoMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {

            velocity *= 0.99f

            val forward = (Vec4(0f,0f,1f,1f) * Mat4().rotate(gameObject.yaw, Vec3(0f,1f,0f))).xyz

            if("LEFT" in keysPressed){
                val speed = STEERING_SPEED * if(drivingWheel < 0f) 2f else 1f

                drivingWheel += dt * speed
            }else
            if("RIGHT" in keysPressed){
                val speed = STEERING_SPEED * if(drivingWheel > 0f) 2f else 1f
                drivingWheel -= dt * speed
            }else if(!("SPACE" in keysPressed) && abs(drivingWheel) > 0.01f){
                drivingWheel -= sign(drivingWheel) * 1f * dt
            }

            if("UP" in keysPressed){
               velocity += dt * CAR_SPEED
            }
            if("DOWN" in keysPressed){
                velocity -= dt * CAR_SPEED
            }

            drivingWheel =  drivingWheel.coerceIn(-PI.toFloat()/4f, PI.toFloat()/4f)

            wheels.forEach { it.pitch += velocity / 3f * dt }


            wheelsTurned = abs(drivingWheel) > 0.05
            if(wheelsTurned){
                turnWheels(dt)
            }else{
                position += forward * velocity * dt
            }
            return true
        }
    }

    private fun turnWheels(dt: Float) {
        val wheelDiff = (wheelOffsetZFront - wheelOffsetZBack)
        val relativeX = tan(PI.toFloat() / 2 - drivingWheel) * wheelDiff
        val leftWheelRotation = atan(wheelDiff / (relativeX - wheelOffsetX))
        val rightWheelRotation = atan(wheelDiff / (relativeX + wheelOffsetX))
        val rotationPoint = (Vec4(relativeX, 0f, wheelOffsetZBack, 1f) * this@Car.modelMatrix).xyz

        wheels[1].yaw = leftWheelRotation
        wheels[2].yaw = rightWheelRotation
        rotationPointWheel.position.set(rotationPoint)
        for ((index, orb) in orbs.withIndex()) {
            val i: Float = index + 1f
            val part = i / 10f
            orb.position.x = tan(PI.toFloat() / 2 - drivingWheel) * (wheelDiff * part)
            orb.position.z = wheelOffsetZFront - wheelDiff * part
        }

        val t1 = Mat4().translate(-rotationPoint)
        val angularVelocity = velocity * dt / (relativeX)
        val r = Mat4().rotate(angularVelocity, Vec3(0f, 1f, 0f))
        val t2 = Mat4().translate(rotationPoint)

        val newMat = modelMatrix * t1 * r * t2

        yaw += angularVelocity
        position.set(newMat.storage[3], newMat.storage[7], newMat.storage[11])
    }

    init {
        move = autoMotion
        position.y = 6f
    }



    override fun draw(vararg uniformProviders: UniformProvider) {
        body.draw(*uniformProviders)
        wheels.forEach { it.draw(*uniformProviders) }
        if(wheelsTurned){
            orbs.forEach { it.draw(*uniformProviders) }
            rotationPointWheel.draw(*uniformProviders)
        }
    }

    override fun update() {
        super.update()
        body.update()
        wheels.forEach { it.update() }
        rotationPointWheel.update()
        orbs.forEach { it.update() }
    }
}