package gameObjects

import GameObject
import Mesh
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI

class Building(position: Vec3,val geometryStorage: GeometryStorage, private val materialStorage: MaterialStorage)
    : GameObject(*geometryStorage.buildingGeometry.map { Mesh(materialStorage.buildingMaterial, it) }.toTypedArray()),
    HasCollisionBody
{
    private fun makeCollisionSpheres(size: Int): List<CollisionSphere> {
        return List(size * size) { i: Int ->
            val x = i % size
            val z = i / size
            val off = 0.67f
            if((x == 0 || x == size-1) || (z == 0 || z == size-1)){
                CollisionSphere(this,
                    off *40f,
                    Vec3( -off + x * off,-off * 1.5f,-off + z * off),
                    geometryStorage,
                    materialStorage
                ).apply {
                    visible = true
                }
            }else
                null

        }.filterNotNull()
    }

    val collisionSpheres: List<CollisionSphere>



    init {

        scale.set(thisScale, thisScale, thisScale)
        this.position.y = thisScale - 0.1f
        this.position.x = position.x
        this.position.z = position.z
        yaw = PI.toFloat()/2 * App.random.nextInt(4)



        this.collisionSpheres = makeCollisionSpheres(3)
    }

    override fun getBodies(): List<CollisionSphere> {
        return collisionSpheres
    }

    override fun update() {
        super.update()
        collisionSpheres.forEach { it.update()}
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        super.draw(*uniformProviders)
        collisionSpheres.forEach {it.draw(*uniformProviders)}
    }

    companion object {
        const val thisScale = 65f
    }
}