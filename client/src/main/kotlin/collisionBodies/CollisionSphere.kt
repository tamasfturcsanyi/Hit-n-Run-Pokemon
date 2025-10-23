package collisionBodies

import GameObject
import Mesh
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3

class CollisionSphere(parent:GameObject,geometryStorage: GeometryStorage,materialStorage: MaterialStorage,val radius:Float, val offset:Vec3 = Vec3.zeros.clone())
    :GameObject()
{
    private var ct = 0f
    var visible = false

    init {
        position.set(offset)
        scale.set(radius/parent.scale.x,radius/parent.scale.x,radius/parent.scale.x)
        this.parent = parent
    }

    fun isCollision(otherBody: CollisionSphere): Boolean {
        if( ct < 0.1f){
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
        ct = 0f
        return true
    }

    fun tick(dt:Float){
        ct += dt
    }
}