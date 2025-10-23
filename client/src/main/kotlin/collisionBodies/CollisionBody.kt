package collisionBodies

import vision.gears.webglmath.Vec3

interface CollisionBody {


    fun collision(otherBody:CollisionBody): Vec3?

    fun isCollision(otherBody: CollisionBody):Boolean

}