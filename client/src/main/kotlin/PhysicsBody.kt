import vision.gears.webglmath.Vec3
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

const val SPEED = 3f

class PhysicsBody {
    val position = Vec3()
    val velocity = Vec3()

    val force = Vec3()

    private val momentum = Vec3()
    val impulse = Vec3()

    private val invMass = 1f
    private val dragC = 2f

    fun move (dt : Float){

        momentum += force * dt * SPEED+ impulse
        velocity.set(momentum * invMass)

        position += velocity * dt *SPEED


        momentum *= exp(-dt * SPEED * dragC * invMass)
        if(abs(momentum.length()) < 0.001f){
            momentum.set(0f,0f,0f)
        }
        force.set(Vec3.zeros.clone())
        impulse.set(Vec3.zeros.clone())
    }

    fun applyGravity(){
        force.y -= 10f
    }
}