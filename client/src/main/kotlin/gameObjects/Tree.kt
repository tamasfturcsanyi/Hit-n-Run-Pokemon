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
    val collisionSphere = CollisionSphere(position,5f)

    val debugSphere = GameObject(*geometryStorage.sphereGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray()).apply {
        this.scale.set(collisionSphere.radius,collisionSphere.radius,collisionSphere.radius)
        this.parent = this@Tree
        this.update()
    }

    init {
        this.position.y = 3f
        this.position.x = position.x
        this.position.z = position.z
        yaw = PI.toFloat()/2 *  App.random.nextInt(4)
    }

    override fun getBodies(): List<CollisionBody> {
        println(collisionSphere.getPosition())
        return listOf(collisionSphere)
    }

    override fun update() {
        super.update()
        debugSphere.update()
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        super.draw(*uniformProviders)
        debugSphere.draw(*uniformProviders)
    }
}