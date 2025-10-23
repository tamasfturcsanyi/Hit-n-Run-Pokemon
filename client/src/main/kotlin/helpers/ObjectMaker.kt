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

    fun makeCityQuad(gl:WebGL2RenderingContext, shaderStorage: ShaderStorage): GameObject {
        val size = 200f
        val paneTexture2D = Texture2D(gl,"media/cross.png")

        val paneProgram = Program(gl,shaderStorage.vsTransform,shaderStorage.fsTextured)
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

    fun makeInfinitePane(gl: WebGL2RenderingContext, shaderStorage: ShaderStorage): GameObject {
        val paneTexture2D = Texture2D(gl,"media/square_city_road.jpg")
        val paneProgram = Program(gl,shaderStorage.vsPane,shaderStorage.fsTextured)
        val paneMaterial = Material(paneProgram).apply {
            this["colorTexture"]?.set( paneTexture2D )
        }
        val paneGeometry = InfinitePane(gl)
        val paneMesh = Mesh(paneMaterial,paneGeometry )

        return GameObject(paneMesh)
    }
}