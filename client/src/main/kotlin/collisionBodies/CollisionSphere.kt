package collisionBodies

import GameObject
import Mesh
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3

class CollisionSphere(
    parent: GameObject,
    val radius: Float,
    val offset: Vec3 = Vec3.zeros.clone(),
    geometryStorage: GeometryStorage? = null,
    materialStorage: MaterialStorage? = null
)
    : GameObject(
    *if(geometryStorage == null || materialStorage == null)
        emptyArray<Mesh>()
    else (geometryStorage.sphereGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray()))
{
    private var ct = 0f
    var visible = !(geometryStorage == null || materialStorage == null)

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


    override fun draw(vararg uniformProviders: UniformProvider) {
        if(visible){
            super.draw(*uniformProviders)
        }
    }
}