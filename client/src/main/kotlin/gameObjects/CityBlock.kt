package gameObjects

import GameObject
import WebGL2RenderingContext
import helpers.GeometryMaker
import helpers.ObjectMaker
import helpers.ShaderMaker
import vision.gears.webglmath.UniformProvider

class CityBlock(val gl: WebGL2RenderingContext, geometryMaker: GeometryMaker, shaderMaker: ShaderMaker) : GameObject() {

    val quad = ObjectMaker.makeCityQuad(gl, shaderMaker).apply {
        parent = this@CityBlock
    }

    val building = ObjectMaker.makeBuilding(gl).apply {
        parent = this@CityBlock
    }

    val tree = ObjectMaker.makeTree(gl,geometryMaker).apply {
        parent = this@CityBlock
    }

    val children = arrayOf(quad,building,tree)

    override fun update() {
        super.update()
        children.forEach { it.update() }
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        children.forEach { it.draw(*uniformProviders) }
    }
}