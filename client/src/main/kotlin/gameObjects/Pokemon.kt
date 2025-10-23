package gameObjects

import GameObject
import JsonLoader
import Mesh
import WebGL2RenderingContext
import helpers.MaterialStorage
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.Vec3
import kotlin.math.PI
import kotlin.math.round
import kotlin.math.sin

class Pokemon(gl: WebGL2RenderingContext, materialStorage: MaterialStorage, offset:Vec3 = Vec3.zeros.clone()):GameObject(*makeMesh(gl,materialStorage)) {
    companion object{
        fun makeMesh(gl:WebGL2RenderingContext, materialStorage: MaterialStorage): Array<Mesh> {
            return JsonLoader().loadMeshes(gl,"media/json/slowpoke/Slowpoke.json",
                materialStorage.pokeMaterial,
                materialStorage.pokeEyeMaterial
            )
        }

        const val SPEED = 3f
    }

    init {
        yaw = PI.toFloat()/2 *  App.random.nextInt(4)
    }

    val dir = (Vec3(0f,0f,1f).xyz1 * Mat4().rotate(yaw, Vec3(0f,1f,0f)) ).xyz

    val pokemonMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {
            position += dir * SPEED * dt

            position.y = (round(sin(t*10f) * 10f ))/10f + 1f

            return position.y > -10f
        }

    }

    init {
        position.set(offset)
        move = pokemonMotion
    }


}