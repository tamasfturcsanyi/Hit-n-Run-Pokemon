package helpers

import Material
import Program
import Texture2D
import WebGL2RenderingContext
import kotlin.math.PI
import Mesh
import TexturedQuadGeometry
import GameObject
import InfinitePane
import vision.gears.webglmath.Vec2


object ObjectMaker {

    fun makeCityQuad(gl:WebGL2RenderingContext, shaderMaker: ShaderMaker): GameObject {
        val size = 200f
        val paneTexture2D = Texture2D(gl,"media/cross.png")

        val paneProgram = Program(gl,shaderMaker.vsTransform,shaderMaker.fsTextured)
        val paneMaterial = Material(paneProgram).apply {
            this["colorTexture"]?.set( paneTexture2D )
        }
        val paneGeometry = TexturedQuadGeometry(gl)
        val paneMesh = Mesh(paneMaterial,paneGeometry )

        val pane = GameObject(paneMesh)
        pane.pitch -= PI.toFloat()/2
        pane.position.y = -size/2f
        pane.scale.set(size,size,size)
        return pane
    }

    fun makeBuilding(gl: WebGL2RenderingContext, offset:Vec2 = Vec2(0f,0f)): GameObject {
        val thisScale = 65f
        return GameObject(*GeometryMaker(gl).buildingGeometry.map { Mesh(MaterialMaker.makeBuildingMaterial(gl),it) }.toTypedArray()).apply {
            scale.set(thisScale,thisScale,thisScale)
            position.y = thisScale - 0.1f
            position.x = offset.x
            position.z = offset.y
            yaw = PI.toFloat()/2 * App.random.nextInt(4)
        }
    }

    fun makeTree(gl: WebGL2RenderingContext, geometryMaker: GeometryMaker,offset:Vec2 = Vec2(0f,0f) ): GameObject {
        return GameObject(*geometryMaker.treeGeometry.map { Mesh(MaterialMaker.makeTreeMaterial(gl), it) }.toTypedArray()).apply {
            position.y = 3f
            position.x = offset.x
            position.z = offset.y
            yaw = PI.toFloat()/2 *  App.random.nextInt(4)
        }
    }

    fun makeInfinitePane(gl: WebGL2RenderingContext): GameObject {
        val shaderMaker = ShaderMaker(gl)

        val paneTexture2D = Texture2D(gl,"media/square_city_road.jpg")
        val paneProgram = Program(gl,shaderMaker.vsPane,shaderMaker.fsTextured)
        val paneMaterial = Material(paneProgram).apply {
            this["colorTexture"]?.set( paneTexture2D )
        }
        val paneGeometry = InfinitePane(gl)
        val paneMesh = Mesh(paneMaterial,paneGeometry )

        return GameObject(paneMesh)
    }
}