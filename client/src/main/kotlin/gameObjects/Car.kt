package gameObjects

import GameObject
import Material
import Mesh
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
        const val WHEEL_OFFSET_X = 7f
        const val WHEEL_OFFSET_Y = -3f
        const val WHEEL_OFFSET_Z_FRONT = 14f
        const val WHEEL_OFFSET_Z_BACK = -11f
    }

    val material:Material = materialStorage.carMaterial

    val body:GameObject = GameObject(*geometryStorage.carBodyGeometry.map { Mesh(materialStorage.carMaterial, it) }.toTypedArray()).apply { parent = this@Car }
    private val wheelGeometry = geometryStorage.wheelGeometry
    private val sphereGeometry = geometryStorage.sphereGeometry

    private val frontZ = 14f
    private val backZ = -13f

    private val collisionBodies = listOf(
        CollisionSphere(this, 8f, Vec3(0f,0f,frontZ) , geometryStorage, materialStorage),
        CollisionSphere(this, 8f, Vec3(0f,0f,0f), geometryStorage, materialStorage),
        CollisionSphere(this, 8f, Vec3(0f,0f,backZ),geometryStorage, materialStorage),
    )

    init {
        position.y = 6f
    }


    private val wheels:List<GameObject> = arrayListOf(
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(WHEEL_OFFSET_X,WHEEL_OFFSET_Y,WHEEL_OFFSET_Z_BACK,1f)
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(WHEEL_OFFSET_X,WHEEL_OFFSET_Y,WHEEL_OFFSET_Z_FRONT,1f)
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(-WHEEL_OFFSET_X,WHEEL_OFFSET_Y,WHEEL_OFFSET_Z_FRONT,1f)
            roll = PI.toFloat()
        },
        GameObject(*wheelGeometry.map { Mesh(material, it) }.toTypedArray()).apply {
            this.parent = body
            position.set(-WHEEL_OFFSET_X,WHEEL_OFFSET_Y,WHEEL_OFFSET_Z_BACK,1f)
            roll = PI.toFloat()
        }
    )

    private val rotationPointWheel = GameObject(*sphereGeometry.map { Mesh(materialStorage.pokeMaterial, it) }.toTypedArray())

    private val orbs:List<GameObject> = List(10) { _ -> GameObject(*sphereGeometry.map { Mesh(materialStorage.phongMaterial2, it) }.toTypedArray()).apply {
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
            }else if("SPACE" !in keysPressed && abs(drivingWheel) > 0.01f){
                drivingWheel -= min(sign(drivingWheel) * 1f * dt, abs(drivingWheel))
            }

            if("UP" in keysPressed){
               velocity += dt * CAR_SPEED
            }
            if("DOWN" in keysPressed){
                velocity -= dt * CAR_SPEED
            }

            drivingWheel = drivingWheel.coerceIn(-PI.toFloat()/4f, PI.toFloat()/4f)

            wheels.forEach { it.pitch += velocity / 3f * dt }


            wheelsTurned = abs(drivingWheel) > 0.05
            if(wheelsTurned){
                turnWheels(dt)
            }else{
                position += forward * velocity * dt
            }

            collisionBodies.forEach { it.tick(dt) }
            collide(interactors)


            return true
        }
    }

    private fun collide(interactors: ArrayList<GameObject>){
        interactors.filter { (it.getPosition() - this.getPosition()).length() < 500f }.filterIsInstance<HasCollisionBody>().filter { h -> h != this }.forEach {
            for (body in it.getBodies()){
                for (ourBody in collisionBodies){
                    if (ourBody.isCollision(body)){
                        val parent = body.parent
                        if(parent is Pokemon ){
                            hitPokemon(parent)
                        }else{
                            velocity *= -1.2f
                        }
                        return
                    }
                }
            }
        }
    }

    private fun hitPokemon(parent: Pokemon) {
        val force = Vec3.makeRandom(maxVal = 50f)
        force.y = 50f
        parent.hit(force)
    }

    private fun turnWheels(dt: Float) {
        val wheelDiff = (WHEEL_OFFSET_Z_FRONT - WHEEL_OFFSET_Z_BACK)
        val relativeX = tan(PI.toFloat() / 2 - drivingWheel) * wheelDiff
        val leftWheelRotation = atan(wheelDiff / (relativeX - WHEEL_OFFSET_X))
        val rightWheelRotation = atan(wheelDiff / (relativeX + WHEEL_OFFSET_X))
        val rotationPoint = (Vec4(relativeX, 0f, WHEEL_OFFSET_Z_BACK, 1f) * this@Car.modelMatrix).xyz

        wheels[1].yaw = leftWheelRotation
        wheels[2].yaw = rightWheelRotation
        rotationPointWheel.position.set(rotationPoint)
        for ((index, orb) in orbs.withIndex()) {
            val i: Float = index + 1f
            val part = i / 10f
            orb.position.x = tan(PI.toFloat() / 2 - drivingWheel) * (wheelDiff * part)
            orb.position.z = WHEEL_OFFSET_Z_FRONT - wheelDiff * part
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
        collisionBodies.forEach { if(it.visible) it.draw(*uniformProviders) }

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
        collisionBodies.forEach { it.update() }
    }

    override fun getBodies(): List<CollisionSphere> {
        return collisionBodies
    }
}