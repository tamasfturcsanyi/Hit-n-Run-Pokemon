package collisionBodies

import vision.gears.webglmath.Vec3

interface HasCollisionBody {
    fun getBodies():List<CollisionSphere>
}