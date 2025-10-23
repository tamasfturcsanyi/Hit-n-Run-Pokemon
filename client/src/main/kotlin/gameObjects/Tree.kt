package gameObjects

import GameObject
import Mesh
import WebGL2RenderingContext
import collisionBodies.CollisionBody
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI

class Tree(position:Vec3,geometryStorage: GeometryStorage,materialStorage: MaterialStorage)
    : GameObject(*geometryStorage.treeGeometry.map { Mesh(materialStorage.treeMaterial, it) }.toTypedArray()),
    HasCollisionBody{
    val collisionSphere:CollisionSphere

    val debugSphere :GameObject


    init {
        this.position.y = 3f
        this.position.x = position.x
        this.position.z = position.z

        this.collisionSphere = CollisionSphere(position,5f)
        this.debugSphere = GameObject(*geometryStorage.sphereGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray()).apply {
            this.scale.set(collisionSphere.radius, collisionSphere.radius, collisionSphere.radius)
            this.update()
        }
        yaw = PI.toFloat()/2 *  App.random.nextInt(4)
    }

    override fun getBodies(): List<CollisionBody> {
        return listOf(collisionSphere)
    }

    override fun update() {
        super.update()
        debugSphere.position.set(collisionSphere.getPosition())
        debugSphere.update()
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        super.draw(*uniformProviders)
        debugSphere.draw(*uniformProviders)
    }
}