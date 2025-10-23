package helpers

import JsonLoader
import WebGL2RenderingContext

class GeometryStorage(val gl: WebGL2RenderingContext) {
    private val jsonLoader = JsonLoader()
    val treeGeometry by lazy { jsonLoader.loadGeometries(gl, "media/json/tree.json") }
    val pokemonGeometry by lazy { jsonLoader.loadGeometries(gl, "media/json/slowpoke/Slowpoke.json") }
    val sphereGeometry by lazy { jsonLoader.loadGeometries(gl, "media/json/sphere.json") }
    val balloonGeometry by lazy { jsonLoader.loadGeometries(gl, "media/json/balloon.json") }
    val cubeGeometry by lazy { jsonLoader.loadGeometries(gl,"media/json/cube.json") }
    val buildingGeometry by lazy { jsonLoader.loadGeometries(gl,"media/json/building.json") }
}