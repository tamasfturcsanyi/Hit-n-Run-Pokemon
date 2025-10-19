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
import org.khronos.webgl.get
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import vision.gears.webglmath.Vec4
import kotlin.math.*


fun Mat4.getYaw(): Float {
    val m = storage
    val r00 = m[0]
    val r10 = m[1]
    return atan2(r10, r00)
}

fun Mat4.getPitch(): Float {
    val m = storage
    val r20 = m[2]
    // Clamp to avoid invalid values due to floating point drift
    val v = (-r20)
    return -asin(v)
}

fun Mat4.getRoll(): Float {
    val m = storage
    val r21 = m[6]
    val r22 = m[10]
    return atan2(r21, r22)
}

fun Mat4.print(){
    val m = storage
    println(""" 
        m00 : ${m[0]}, m01: ${m[4]}, m02: ${m[8]}, m03: ${m[12]},
        m10 : ${m[1]}, m11: ${m[5]}, m12: ${m[9]}, m13: ${m[13]},
        m20 : ${m[2]}, m21: ${m[6]}, m22: ${m[10]}, m23: ${m[14]},
        m30 : ${m[3]}, m31: ${m[7]}, m32: ${m[11]}, m33: ${m[15]}
    """.trimIndent())
}


class Car(gl: WebGL2RenderingContext) : GameObject() {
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
    val body:GameObject = GameObject(*makeBodyGeometries(gl).map { Mesh(makeCarMaterial(gl), it) }.toTypedArray()).apply { parent = this@Car }
    private val wheelGeometry = makeWheelGeometries(gl)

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

    var drivingWheel = 0f
    var velocity = 0f

    val autoMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {

            if("SPACE" in keysPressed){
                yaw += dt
//                if(yaw > 2f * PI.toFloat()){
//                    yaw = 0f
//                }
                if(yaw > PI.toFloat()){
                    yaw = -PI.toFloat()
                }
                //yaw %= 2 * PI.toFloat()
                //println("Yaw: Acctual:${yaw} Func:${modelMatrix.getPitch()} ")
                //modelMatrix.print()

                //pitch += dt
                //println("Pitch: Acctual:${pitch} Func:${modelMatrix.getPitch()} ")

                //roll += dt
                //println("Roll: Acctual:${roll} Func:${modelMatrix.getRoll()} ")
            }

            velocity *= 0.99f

            val forward = (Vec4(0f,0f,1f,1f) * Mat4().rotate(gameObject.yaw, Vec3(0f,1f,0f))).xyz

            if("LEFT" in keysPressed){
                drivingWheel += dt
            }else
            if("RIGHT" in keysPressed){
                drivingWheel -= dt
            }else{
                drivingWheel *= 0.9f
            }

            if("UP" in keysPressed){
               velocity += dt * 30.0f
            }
            if("DOWN" in keysPressed){
                velocity -= dt * 30.0f
            }

            drivingWheel =  drivingWheel.coerceIn(-1f, 1f)
            wheels.forEach { it.yaw = drivingWheel }
            val relativeX = (sign(drivingWheel)*2f -drivingWheel) * 100f
            val rotationPoint =  (Vec4(relativeX, 0f, wheelOffsetZBack, 1f) * this@Car.modelMatrix).xyz
            //val rotationPoint =  Vec3(100f,0f,0f)
            rotationPointWheel.position.set(rotationPoint)

            if(abs(drivingWheel) > 0.1){
                val t1 = Mat4().translate(-rotationPoint)
                val angularVelocity = velocity * dt  / (relativeX)
                val r = Mat4().rotate(angularVelocity, Vec3(0f,1f,0f))
                val t2 = Mat4().translate(rotationPoint)

                val newMat = modelMatrix * t1 * r * t2

                yaw += angularVelocity
                //-PI.toFloat()/2 + atan2(newMat.storage[0],newMat.storage[1])
                position.set(newMat.storage[3], newMat.storage[7], newMat.storage[11])
                //position.set(position.xyz1 * t1 * r * t2)s
            }else{
                position += forward * velocity * dt
            }
            return true
        }
    }
    init {
        move = autoMotion
    }



    override fun draw(vararg uniformProviders: UniformProvider) {
        //super.draw(*uniformProviders)
        body.draw(*uniformProviders)
        wheels.forEach { it.draw(*uniformProviders) }
        rotationPointWheel.draw(*uniformProviders)
    }

    override fun update() {
        super.update()
        body.update()
        wheels.forEach { it.update() }
        rotationPointWheel.update()
    }
}