package gameObjects

import App
import GameObject
import WebGL2RenderingContext
import collisionBodies.CollisionBody
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import gameObjects.Building.Companion.thisScale
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ObjectMaker
import helpers.ShaderStorage
import vision.gears.webglmath.UniformProvider
import vision.gears.webglmath.Vec2
import vision.gears.webglmath.Vec3

const val TREE_CHANCE = 0.2f

class CityBlock(val gl: WebGL2RenderingContext,val geometryStorage: GeometryStorage,shaderStorage: ShaderStorage,val materialStorage: MaterialStorage, border:Boolean = false) : GameObject(),HasCollisionBody {

    val children :List<GameObject>

    val spheres = makeCollisionSpheres(3)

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



        children = fixChildren
        children.forEach { it.parent = this }
    }

    override fun update() {
        super.update()
        children.forEach { it.update() }
        spheres.forEach { it.update() }
    }

    override fun draw(vararg uniformProviders: UniformProvider) {
        children.forEach { it.draw(*uniformProviders) }
        spheres.forEach { it.draw(*uniformProviders) }
    }

    override fun getBodies(): List<CollisionBody> {
        return children.filterIsInstance<HasCollisionBody>().map { it.getBodies() }.flatten() + spheres
    }

    private fun makeCollisionSpheres(size: Int): List<CollisionSphere> {
        return List(size * size) { i: Int ->
            val x = i % size
            val z = i / size
            val off = thisScale /size
            if((x == 0 || x == size-1) || (z == 0 || z == size-1)){
                CollisionSphere(this, this.geometryStorage, materialStorage, thisScale /size, Vec3(off + x * off * 2f,-off, off + z * off * 2f) ).apply { visible = true }
            }else
                null

        }.filterNotNull()
    }

    private fun updateCollisionSpheres(size: Int, spheres:List<CollisionSphere>) {
        for(i in 0 until size*size) {
            val x = i % size
            val z = i / size
            val off = thisScale/size
            if((x == 0 || x == size-1) || (z == 0 || z == size-1)){
                spheres[i].apply {
                    position.set(off + x * off * 2f,-off, off + z * off * 2f)
                }
            }
        }
    }
}