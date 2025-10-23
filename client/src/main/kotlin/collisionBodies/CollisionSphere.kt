package collisionBodies

import vision.gears.webglmath.Vec3
import kotlin.math.abs

class CollisionSphere(private val _position:Vec3, val radius:Float, val offset:Vec3 = Vec3.zeros.clone()):CollisionBody {

    val ogOffset = offset.clone()
    fun getPosition() = _position + offset

    override fun collision(otherBody: CollisionBody): Vec3? {
        if(otherBody !is CollisionSphere){
            return null
        }

        val diff = getPosition() - otherBody.getPosition()
        val dist = diff.length()
        if (dist < 0.01f){
            return null
        }

        if(dist > radius + otherBody.radius){
            return null
        }

        val force=(diff.normalize())

        val forceLength = radius + otherBody.radius - dist

        println(forceLength)
        return force * 100f / forceLength
    }

    override fun isCollision(otherBody: CollisionBody): Boolean {
        if(otherBody !is CollisionSphere){
            return false
        }

        val diff = getPosition() - otherBody.getPosition()
        val dist = diff.length()
        if (dist < 0.01f){
            return false
        }

        if(dist > radius + otherBody.radius){
            return false
        }

        //println("dog")
        return true
    }
}