package collisionBodies

import vision.gears.webglmath.Vec3
import kotlin.math.abs

class CollisionSphere(val position:Vec3, val radius:Float):CollisionBody {
    override fun collision(otherBody: CollisionBody): Vec3 {
        if(otherBody !is CollisionSphere){
            return Vec3.zeros.clone()
        }

        val diff = position - otherBody.position
        val dist = diff.length()

        if(dist > radius + otherBody.radius){
            return Vec3.zeros.clone()
        }
        val force=(diff.normalize())

        val forceLength = abs(dist - radius - otherBody.radius)

        return force*forceLength
    }
}