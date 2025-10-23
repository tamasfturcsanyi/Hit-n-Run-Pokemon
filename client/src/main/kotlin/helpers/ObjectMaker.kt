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

object ObjectMaker {
    fun makeCityQuad(gl:WebGL2RenderingContext, shaderMaker: ShaderMaker): GameObject {
        val size = 250f
        val paneTexture2D = Texture2D(gl,"media/square_city_road.jpg")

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

    fun makeBuilding(gl: WebGL2RenderingContext): GameObject {
        val thisScale = 65f
        return GameObject(*GeometryMaker(gl).buildingGeometry.map { Mesh(MaterialMaker.makeBuildingMaterial(gl),it) }.toTypedArray()).apply {
            scale.set(thisScale,thisScale,thisScale)
            position.y = thisScale - 0.1f
            position.x = -50f
            position.z = -50f
        }
    }

    fun makeTree(gl: WebGL2RenderingContext, geometryMaker: GeometryMaker): GameObject {
        return GameObject(*geometryMaker.treeGeometry.map { Mesh(MaterialMaker.makeTreeMaterial(gl), it) }.toTypedArray()).apply {
            position.y = 3f
            position.x = -120f
            position.z = 200f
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