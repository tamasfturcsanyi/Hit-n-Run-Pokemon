package gameObjects

import App
import GameObject
import WebGL2RenderingContext
import collisionBodies.CollisionBody
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ObjectMaker
import helpers.ShaderStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec2

const val TREE_CHANCE = 0.2f

class CityBlock(val gl: WebGL2RenderingContext, geometryStorage: GeometryStorage, shaderStorage: ShaderStorage, materialStorage: MaterialStorage, border:Boolean = false) : GameObject(),HasCollisionBody {

    val children :List<GameObject>

    init {
        val v1 = Vec2(-135f,-135f)
        val v2 = Vec2(135f,-135f)
        val v3 = Vec2(-135f,135f)
        val v4 = Vec2(135f,135f)

        val fixChildren = mutableListOf(
            ObjectMaker.makeCityQuad(gl, shaderStorage),
            if(App.random.nextFloat() > TREE_CHANCE || border) ObjectMaker.makeBuilding(gl,materialStorage ,v1) else ObjectMaker.makeTree(geometryStorage,materialStorage, v1),
            if(App.random.nextFloat() > TREE_CHANCE|| border) ObjectMaker.makeBuilding(gl,materialStorage,v2) else ObjectMaker.makeTree(geometryStorage,materialStorage, v2),
            if(App.random.nextFloat() > TREE_CHANCE|| border) ObjectMaker.makeBuilding(gl,materialStorage,v3) else ObjectMaker.makeTree(geometryStorage,materialStorage, v3),
            if(App.random.nextFloat() > TREE_CHANCE|| border) ObjectMaker.makeBuilding(gl,materialStorage,v4) else ObjectMaker.makeTree(geometryStorage,materialStorage, v4),
        )
        val place = Vec2(135f,0f)
        for(i in 0 until 4){
            place.set(place.y,-place.x)
            if(App.random.nextInt(10) == 0 || border){
                fixChildren += ObjectMaker.makeBuilding(gl,materialStorage,place)
            }
        }



        children = fixChildren
        children.forEach { it.parent = this }
    }

    override fun update() {
        super.update()
        children.forEach { it.update() }
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        children.forEach { it.draw(*uniformProviders) }
    }

    override fun getBodies(): List<CollisionBody> {
        return children.filterIsInstance<HasCollisionBody>().map { it.getBodies() }.flatten()
    }
}