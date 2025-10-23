package gameObjects

import GameObject
import Mesh
import collisionBodies.CollisionBody
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI

class Building(position: Vec3, geometryStorage: GeometryStorage, materialStorage: MaterialStorage)
    : GameObject(*geometryStorage.buildingGeometry.map { Mesh(materialStorage.buildingMaterial, it) }.toTypedArray()),
    HasCollisionBody{

    val collisionSpheres: List<CollisionSphere>



    init {
        val thisScale = 65f

        scale.set(thisScale,thisScale,thisScale)
        this.position.y = thisScale - 0.1f
        this.position.x = position.x
        this.position.z = position.z
        yaw = PI.toFloat()/2 * App.random.nextInt(4)

        //collisionSpheres = listOf()
        this.collisionSpheres = listOf(
            CollisionSphere(this,geometryStorage,materialStorage,5f).apply { visible = true },

        )
    }

    override fun getBodies(): List<CollisionBody> {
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
}