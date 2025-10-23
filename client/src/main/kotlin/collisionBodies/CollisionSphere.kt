package collisionBodies

import vision.gears.webglmath.Vec3
import kotlin.math.abs

class CollisionSphere(val position:Vec3, val radius:Float):CollisionBody {
    override fun collision(otherBody: CollisionBody): Vec3? {
        if(otherBody !is CollisionSphere){
            return null
        }

        val diff = position - otherBody.position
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
}