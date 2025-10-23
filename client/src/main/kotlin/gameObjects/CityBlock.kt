package gameObjects

import GameObject
import WebGL2RenderingContext
import helpers.GeometryMaker
import helpers.ObjectMaker
import helpers.ShaderMaker
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec2
import kotlin.random.Random

const val TREE_CHANCE = 0.3f

class CityBlock(val gl: WebGL2RenderingContext, geometryMaker: GeometryMaker, shaderMaker: ShaderMaker) : GameObject() {

    val children :Array<GameObject>

    init {
        val v1 = Vec2(-135f,-135f)
        val v2 = Vec2(135f,-135f)
        val v3 = Vec2(-135f,135f)
        val v4 = Vec2(135f,135f)

        children = arrayOf(
            ObjectMaker.makeCityQuad(gl, shaderMaker),
            if(App.random.nextFloat() > TREE_CHANCE) ObjectMaker.makeBuilding(gl,v1) else ObjectMaker.makeTree(gl,geometryMaker, v1),
            if(App.random.nextFloat() > TREE_CHANCE) ObjectMaker.makeBuilding(gl,v2) else ObjectMaker.makeTree(gl,geometryMaker, v2),
            if(App.random.nextFloat() > TREE_CHANCE) ObjectMaker.makeBuilding(gl,v3) else ObjectMaker.makeTree(gl,geometryMaker, v3),
            if(App.random.nextFloat() > TREE_CHANCE) ObjectMaker.makeBuilding(gl,v4) else ObjectMaker.makeTree(gl,geometryMaker, v4),
        )


        children.forEach { it.parent = this }
    }

    override fun update() {
        super.update()
        children.forEach { it.update() }
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        children.forEach { it.draw(*uniformProviders) }
    }
}