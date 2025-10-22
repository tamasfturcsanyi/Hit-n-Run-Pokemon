package gameObjects

import GameObject
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.exp

class Helicopter(val car: Car) : GameObject() {
    override fun draw(vararg uniformProviders: UniformProvider) {
        // invisible
    }
    private val offset = Vec3(0f, 40f, -30f)

    private val velocity = Vec3()
    private val momentum = Vec3()
    private val force = Vec3()
    private val invMass = 1f
    private val dragC = 2f

    private var angularVelocity = 0f
    private var angularMomentum = 0f
    private var torque = 0f


    private val helicopterMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {
            val targetPos = car.position + ((offset).xyz0 * car.modelMatrix).xyz
            force.set(targetPos - gameObject.position)
            force *= 2f

            momentum += force * dt
            velocity.set(momentum * invMass)

            position += velocity * dt
            momentum *= exp(-dt * dragC * invMass)

//            var targetYaw = PI.toFloat() + car.yaw - yaw
//            //var targetYaw = PI.toFloat() + atan2(car.position.x - gameObject.position.x,car.position.z - gameObject.position.z)
//            torque = targetYaw - gameObject.yaw
//
//            angularMomentum += torque * dt
//            angularVelocity = angularMomentum * invMass
//
//            yaw += angularVelocity * dt
//            angularMomentum *= exp(-dt * dragC * invMass)

            return true
        }
    }
    init {
        position.set(offset)
        move = helicopterMotion
    }
}