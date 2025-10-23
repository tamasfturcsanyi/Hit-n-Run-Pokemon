package gameObjects

import GameObject
import WebGL2RenderingContext
import collisionBodies.CollisionBody
import collisionBodies.CollisionSphere
import collisionBodies.HasCollisionBody
import gameObjects.Building.Companion.thisScale
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ShaderStorage
import vision.gears.webglmath.Vec3

class City(size: Int = 9,val gl:WebGL2RenderingContext,val geometryStorage: GeometryStorage,val shaderStorage: ShaderStorage,val materialStorage: MaterialStorage):GameObject(),HasCollisionBody {

    val blocks = makeCity(size)

    val spheres = makeCollisionSpheres(3)

    override fun getBodies(): List<CollisionBody> {
        TODO("Not yet implemented")
    }


    private fun makeCity(size: Int): Array<CityBlock> {
        return Array(size * size) { i: Int ->
            val x = i % size
            val z = i / size
            CityBlock(gl, geometryStorage, shaderStorage, materialStorage, (x == 0 || x == size-1) || (z == 0 || z == size-1)).apply {
                position.x = x * 400f - (size-1) * 200
                position.z = z * 400f - (size-1) * 200
            }
        }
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
}