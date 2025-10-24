package gameObjects

import App
import GameObject
import WebGL2RenderingContext
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ObjectMaker
import helpers.ShaderStorage
import rotate
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec3
import kotlin.math.PI

const val TREE_CHANCE = 0.2f
const val CAR_CHANCE = 0.1f

class CityBlock(val gl: WebGL2RenderingContext,geometryStorage: GeometryStorage,shaderStorage: ShaderStorage,materialStorage: MaterialStorage, border:Boolean = false) : GameObject(),HasCollisionBody {

    val children :List<GameObject>

    var spawned = border

    val cityBlockMotion = object : Motion(this) {
        override fun invoke(
            dt: Float,
            t: Float,
            keysPressed: Set<String>,
            interactors: ArrayList<GameObject>,
            spawn: ArrayList<GameObject>
        ): Boolean {
            if(!spawned){
                spawned = true
                val x = 47f * if(App.random.nextBoolean()) -1f else 1f
                val z = 47f * if(App.random.nextBoolean()) -1f else 1f
                spawn += Pokemon(gl,materialStorage,Vec3(x,0f,z)).apply {
                    parent = gameObject
                    speed += App.random.nextFloat()*30f
                }
            }

            return true
        }
    }

    init {
        val v1 = Vec3(-135f,0f,-135f)
        val v2 = Vec3(135f,0f,-135f)
        val v3 = Vec3(-135f,0f,135f)
        val v4 = Vec3(135f,0f,135f)

        val fixChildren = mutableListOf(
            ObjectMaker.makeCityQuad(gl, shaderStorage),
            if(App.random.nextFloat() > TREE_CHANCE || border) Building(v1,geometryStorage,materialStorage) else Tree(v1,geometryStorage,materialStorage),
            if(App.random.nextFloat() > TREE_CHANCE|| border) Building(v2,geometryStorage,materialStorage) else Tree(v2,geometryStorage,materialStorage),
            if(App.random.nextFloat() > TREE_CHANCE|| border) Building(v3,geometryStorage,materialStorage) else Tree(v3,geometryStorage,materialStorage),
            if(App.random.nextFloat() > TREE_CHANCE|| border) Building(v4,geometryStorage,materialStorage) else Tree(v4,geometryStorage,materialStorage),
        )
        val place = Vec3(135f,0f,0f)
        for(i in 0 until 4){
            place.set(place.z,0f,-place.x)
            if(App.random.nextInt(10) == 0 || border){
                fixChildren += Building(place,geometryStorage,materialStorage)
            }
        }

        if(App.random.nextFloat() < CAR_CHANCE){
            println("hello")
            fixChildren.add(Car(geometryStorage,materialStorage).apply {
                this.position.z = 120f
                this.position.x = 60f
                yaw = App.random.nextInt(4) * PI.toFloat()/2f
                position.set(position.rotate(yaw))
            })
        }

        move = cityBlockMotion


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

    override fun getBodies(): List<CollisionSphere> {
        return children.filterIsInstance<HasCollisionBody>().map { it.getBodies() }.flatten()
    }
}