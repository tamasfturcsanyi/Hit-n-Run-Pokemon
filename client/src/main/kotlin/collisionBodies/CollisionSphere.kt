package collisionBodies

import GameObject
import Mesh
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3

class CollisionSphere(parent:GameObject,geometryStorage: GeometryStorage,materialStorage: MaterialStorage,val radius:Float, val offset:Vec3 = Vec3.zeros.clone())
    :CollisionBody, GameObject(*geometryStorage.sphereGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray())
{
    private var ct = 0f
    var visible = false

    init {
        position.set(offset)
        scale.set(radius/parent.scale.x,radius/parent.scale.x,radius/parent.scale.x)
        this.parent = parent
    }

    fun getPosition() = (position.xyz1 * parent!!.modelMatrix).xyz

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
        if(otherBody !is CollisionSphere || ct < 0.1f){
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

    override fun draw(vararg uniformProviders: UniformProvider) {
        if(visible){
            super.draw(*uniformProviders)
        }
    }
}