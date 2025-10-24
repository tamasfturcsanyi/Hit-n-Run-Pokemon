package gameObjects

import GameObject
import PhysicsBody
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.exp

class Helicopter(val car: Car) : GameObject() {
    override fun draw(vararg uniformProviders: UniformProvider) {
        // invisible
    }

    fun reset() {
        position.set(0f,0f,0f)
        physicsBody.reset()
        lookAt.set(car.position)

        angularMomentum = 0f
    }

    private val offset = Vec3(0f, 40f, -30f)

    private val physicsBody = PhysicsBody()

    val lookAt = Vec3(car.position)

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
            val diff = targetPos - gameObject.position
            offset.y = 10f + diff.length()/2
            physicsBody.force.set( (diff * 2f) )

            physicsBody.move(dt)

            position.set(physicsBody.position)

            val lookatDiff = car.position - lookAt
            //var targetYaw = PI.toFloat() + atan2(car.position.x - gameObject.position.x,car.position.z - gameObject.position.z)
            torque = lookatDiff.length()/4f

            angularMomentum += torque * dt
            angularVelocity = angularMomentum

            angularMomentum *= exp(-dt)

            lookAt += lookatDiff * dt * angularVelocity
            return true
        }
    }
    init {
        position.set(offset)
        physicsBody.position.set(position)
        move = helicopterMotion
    }
}