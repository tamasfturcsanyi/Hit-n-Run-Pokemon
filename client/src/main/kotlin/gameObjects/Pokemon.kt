package gameObjects

import GameObject
import JsonLoader
import Mesh
import PhysicsBody
import WebGL2RenderingContext
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.MaterialStorage
import outOfBounds
import vision.gears.webglmath.Mat4
import vision.gears.webglmath.Vec3
import kotlin.math.PI
import kotlin.math.round
import kotlin.math.sin

class Pokemon(gl: WebGL2RenderingContext, materialStorage: MaterialStorage, offset:Vec3 = Vec3.zeros.clone())
    :GameObject(*makeMesh(gl,materialStorage)),
    HasCollisionBody
{
    companion object{
        fun makeMesh(gl:WebGL2RenderingContext, materialStorage: MaterialStorage): Array<Mesh> {
            return JsonLoader().loadMeshes(gl,"media/json/slowpoke/Slowpoke.json",
                materialStorage.pokeMaterial,
                materialStorage.pokeEyeMaterial
            )
        }

        var count = 0

        var nDied = 0

        const val SPEED = 30f
        const val SIMULATION_SPEED = 3f
    }

    val physicsBody = PhysicsBody()
    var flying = false

    val sphere = CollisionSphere(this,5f)

    init {
        ++count
        yaw = PI.toFloat()/2 *  App.random.nextInt(4)
    }

    val dir = (Vec3(0f,0f,1f).xyz1 * Mat4().rotate(yaw, Vec3(0f,1f,0f)) ).xyz

    private val pokemonMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {
            if(!flying){
                position += dir * SPEED * dt
                position.y = (round(sin(t*10f) * 10f ))/10f + 1f
                if(getPosition().outOfBounds()){
                    dir *= -1f
                    yaw += PI.toFloat()
                }

                return true
            }
            physicsBody.applyGravity()
            println(physicsBody.force.x)

            physicsBody.move(dt * SIMULATION_SPEED)
            position.set(physicsBody.position)

            return position.y > -10f
        }

    }

    init {
        position.set(offset)
        move = pokemonMotion
    }

    fun hit(force:Vec3){
        if(flying){
            return
        }

        ++nDied
        physicsBody.position.set(position)
        flying = true
        pitch = PI.toFloat()
        physicsBody.impulse.set(force)
    }

    override fun getBodies(): List<CollisionSphere> {
        return listOf(sphere)
    }


}