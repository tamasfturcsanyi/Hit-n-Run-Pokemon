package gameObjects

import GameObject
import Material
import Mesh
import PhysicsBody
import collisionBodies.CollisionBody
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import org.khronos.webgl.get
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import vision.gears.webglmath.Vec4
import kotlin.math.*


private const val CAR_SPEED = 100.0f
private const val STEERING_SPEED = 0.5f

class  Car(geometryStorage: GeometryStorage, materialStorage: MaterialStorage) : GameObject(),HasCollisionBody {
    companion object{
        const val wheelOffsetX = 7f
        const val wheelOffsetY = -3f
        const val wheelOffsetZFront = 14f
        const val wheelOffsetZBack = -11f
    }

    val material:Material = materialStorage.carMaterial

    val body:GameObject = GameObject(*geometryStorage.carBodyGeometry.map { Mesh(materialStorage.carMaterial, it) }.toTypedArray()).apply { parent = this@Car }
    private val wheelGeometry = geometryStorage.wheelGeometry
    private val sphereGeometry = geometryStorage.sphereGeometry


    private val collisionBody = CollisionSphere(position, 10f)
    private val collisionSphere = GameObject(*sphereGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray()).apply {
        this.scale.set(collisionBody.radius,collisionBody.radius,collisionBody.radius)
        this.parent = this@Car
    }

    private val physicsBody = PhysicsBody()
    init {
        position.y = 6f
        physicsBody.position.set(position)
    }


    private val collisionSphere2 = GameObject(*sphereGeometry.map { Mesh(materialStorage.phongMaterial2, it) }.toTypedArray()).apply {
        this.position.z = 10f
        this.scale.set(0.1f,0.1f,0.1f)
        this.parent = this@Car
    }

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
            collide(interactors,dt)


            //physicsBody.move(dt)
            //position += physicsBody.velocity * dt
            //physicsBody.position.set(position)

            return true
        }
    }

    private fun collide(interactors: ArrayList<GameObject>, dt: Float){
        val force = Vec3.zeros.clone()
        interactors.filterIsInstance<HasCollisionBody>().filter { h -> h != this }.forEach {
            for (body in it.getBodies()){
                val col = collisionBody.collision(body) ?: continue
                force += col
            }
        }
        //physicsBody.impulse.set(physicsBody.impulse + force)
        //position += force * dt
        if(force.length() > 0.1f){
            velocity *= -1.5f
        }
        //println("x: ${force.x},y: ${force.y}, z: ${force.z}")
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




    override fun draw(vararg uniformProviders: UniformProvider) {
        body.draw(*uniformProviders)
        wheels.forEach { it.draw(*uniformProviders) }
        collisionSphere.draw(*uniformProviders)
        collisionSphere2.draw(*uniformProviders)
        if(wheelsTurned){
            orbs.forEach { it.draw(*uniformProviders) }
            rotationPointWheel.draw(*uniformProviders)
        }
    }

    override fun update() {
        collisionBody.position.set(position)
        super.update()
        body.update()
        wheels.forEach { it.update() }
        rotationPointWheel.update()
        orbs.forEach { it.update() }
        collisionSphere.update()
        collisionSphere2.update()
    }

    override fun getBodies(): List<CollisionBody> {
        return listOf(collisionBody)
    }
}