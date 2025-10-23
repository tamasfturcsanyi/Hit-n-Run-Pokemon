import gameObjects.Car
import gameObjects.CityBlock
import gameObjects.Helicopter
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ShaderStorage
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLDivElement
import org.khronos.webgl.WebGLRenderingContext as GL
import vision.gears.webglmath.*
import kotlin.js.Date
import kotlin.math.*
import kotlin.random.Random


enum class RenderModes{
  NORMAL,
  //ROLL,
  EDGE,
  MOTION_BLUR,
  //FOCUS
}

enum class CameraModes{
  Helicopter,
  GTA1,
  Selfie,
  Hood,
  Free
}

private const val FOCUS_ADJUSTMENT = 5.5f

class Scene (
    val gl : WebGL2RenderingContext,
    val overlay : HTMLDivElement,
    val canvas : HTMLCanvasElement
) : UniformProvider("scene") {

  private lateinit var defaultFramebuffer : DefaultFramebuffer
  private lateinit var postProcFramebuffer: Framebuffer
  private lateinit var horizontalMinMaxFramebuffer: Framebuffer

  lateinit var framebuffers: Array<Framebuffer>

  val framebufferCube = FramebufferCube(gl,1,512)
  var frameCount = 0

  val quadGeometry = TexturedQuadGeometry(gl)
  val flipQuadGeometry = FlipQuadGeometry(gl)

  val shaderStorage = ShaderStorage(gl)
  val materialStorage = MaterialStorage(gl,shaderStorage)
  val geometryStorage = GeometryStorage(gl)


  val postProcRollProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsRoll)
  val postProcRollMaterial = Material(postProcRollProgram)
  val postProcRollMesh = Mesh(postProcRollMaterial, flipQuadGeometry)

  val horizontMinMaxProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsHorizontMinMax)
  val horizontMaterial = Material(horizontMinMaxProgram)
  val postProcHorizontMesh = Mesh(horizontMaterial,flipQuadGeometry)

  val verticalMinMaxProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsVerticMinMax)
  val verticMaterial = Material(verticalMinMaxProgram)
  val edgeMesh = Mesh(verticMaterial,flipQuadGeometry)

  val showMesh = Mesh(Material(Program(gl, shaderStorage.vsQuad, shaderStorage.fsShow)), flipQuadGeometry)

  val backgroundProgram = Program(gl, shaderStorage.vsQuad, shaderStorage.fsBackground)
  val backgroundMaterial = Material(backgroundProgram)
  private val prefix = "media/skybox/clouds1/"
  val skyCubeTexture = TextureCube(gl,
     "${prefix}clouds1_east.bmp","${prefix}clouds1_west.bmp",
    "${prefix}clouds1_up.bmp", "${prefix}clouds1_down.bmp",
    "${prefix}clouds1_north.bmp", "${prefix}clouds1_south.bmp"
    )
  init {
    backgroundMaterial["envTexture"]?.set( skyCubeTexture )
  }
  val backgroundMesh = Mesh(backgroundMaterial, quadGeometry)

  private val jsonLoader = JsonLoader()

  val poke = jsonLoader.loadMeshes(gl,"media/json/slowpoke/Slowpoke.json",
    makePokeMaterial(),
    makePokeEyeMaterial()
  )





  val texturedProgram = Program(gl,shaderStorage.vsTrafo,shaderStorage.fs2DTextured)
  val texturedMaterial = Material(texturedProgram).apply {
    this["colorTexture"]?.set(Texture2D(gl,"media/steeringWheel.png"))
  }

  val envmappedProgram = Program(gl,shaderStorage. vsTransform, shaderStorage.fsEnvmapped)
  val envmappedMaterial = Material(envmappedProgram).apply {
    this["kr"]?.set(Vec3(0.33f, 0.33f, 0.2f))
    this["environment"]?.set(framebufferCube.targets[0])
  }

  val blurProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsBlur)
  val blurMesh = Mesh(Material(blurProgram), flipQuadGeometry)

  val lightPos = Vec4(-1.0f, 1.0f, 0.5f, 0.0f)


  fun makeSpin(gameObject: GameObject): GameObject.Motion {
    return object : GameObject.Motion(gameObject) {
      override fun invoke(
        dt: Float,
        t: Float,
        keysPressed: Set<String>,
        interactors: ArrayList<GameObject>,
        spawn: ArrayList<GameObject>
      ): Boolean {
        gameObject.pitch += dt * 5f
        gameObject.pitch += dt * 5f
        return true
      }
  }
  }


  private fun makePokeMaterial():Material {


    val texturedPhongProgram = Program(gl,shaderStorage.vsTransform,shaderStorage.fsTexturedPhong)

    val pokeMaterial = Material(texturedPhongProgram).apply {
      this["colorTexture"]?.set(Texture2D(gl,"media/json/slowpoke/YadonDh.png"))
      this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
      this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
      this["shininess"]?.set(100f)
    }

    return pokeMaterial
  }

  private fun makePokeEyeMaterial():Material {
    val texturedPhongProgram = Program(gl,shaderStorage.vsTransform,shaderStorage.fsTexturedPhong)

    val pokeMaterial = Material(texturedPhongProgram).apply {
      this["colorTexture"]?.set(Texture2D(gl,"media/json/slowpoke/YadonEyeDh.png"))
      this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
      this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
      this["shininess"]?.set(100f)
    }

    return pokeMaterial
  }

  val gameObjects = ArrayList<GameObject>()
  private val car = Car(geometryStorage, materialStorage).apply {
    move = autoMotion
  }
  private val otherCars = listOf(
    Car(geometryStorage, materialStorage).apply {
      this.position.z = 120f
      this.position.x = 60f
    },
    Car(geometryStorage, materialStorage).apply {
      this.position.x = 60f
      this.position.z = 300f
    },
  )
  private val helicopter = Helicopter(car)
  private val blue = GameObject(*poke)
  private val steeringWheel = GameObject(Mesh(texturedMaterial, TexturedQuadGeometry(gl)))


  init {
    steeringWheel.scale.set(0.5f,0.5f,0.5f)
  }

  private fun updateSteeringWheel(){
    steeringWheel.roll = car.drivingWheel * 8f
    steeringWheel.update()
  }

  private fun resizeSteeringWheel(){
    val x = -1 + (canvas.width + 512f)/1024f
    val y = 1 - (canvas.height + 512f)/1024f
    steeringWheel.position.x = x
    steeringWheel.position.y = y
  }

  private fun makeCity(size: Int): Array<GameObject> {
    return Array(size * size) { i: Int ->
      val x = i % size
      val z = i / size
      CityBlock(gl, geometryStorage, shaderStorage, materialStorage, (x == 0 || x == size-1) || (z == 0 || z == size-1)).apply {
        position.x = x * 400f - (size-1) * 200
        position.z = z * 400f - (size-1) * 200
      }
    }
  }

  private var city = makeCity(1)

  init {
    gameObjects += car
    gameObjects += otherCars
    gameObjects += helicopter
    gameObjects += city
    gameObjects.add(
      GameObject(*geometryStorage.balloonGeometry.map { Mesh(materialStorage.phongMaterial2, it) }.toTypedArray()).apply {
        position.set(50f,100f,30f,1f)
      }
    )


    gameObjects.add(GameObject(*geometryStorage.sphereGeometry.map { Mesh(envmappedMaterial, it) }.toTypedArray()).apply {
      position.set(lightPos * 100f)
    })
    val radius = 27f
    for (i in 0 until 5) {
      gameObjects += GameObject(*geometryStorage.pokemonGeometry.map { Mesh(materialStorage.phongMaterial, it) }.toTypedArray()).apply{
        val phi = i.toFloat() / 5f * PI.toFloat() * 2f
        yaw = i.toFloat()
        position.set(
          cos(phi) * radius,
          -10f,
          sin(phi) * radius
        )
      }
    }

    gameObjects += blue
  }

  val lights = Array<Light>(1) { Light(it) }
  init{
    lights[0].position.set(lightPos.normalize())
    lights[0].powerDensity.set(5.0f, 5.0f, 5.0f)
  }

  val camera = PerspectiveCamera()
  val hudCamera = OrthoCamera()
  val confusedCamera = PerspectiveCamera()  
  var focalDistance = 15f


  /*
  *      PI/2
  *        |
  *  PI -------0
  *        |
  *     -PI/2
  * */

  val cubeCameras = arrayOf(
    PerspectiveCamera().apply{
      fov = PI.toFloat()/2f
      yaw = -PI.toFloat()/2f
      roll = PI.toFloat()
      update()
    }, // +X
    PerspectiveCamera().apply {
      fov = PI.toFloat() / 2f
      yaw = PI.toFloat() / 2f
      roll = PI.toFloat()
      update()
    }, // -X
    PerspectiveCamera().apply{
      fov = PI.toFloat() / 2f
      pitch = PI.toFloat() / 2f
      roll = 0f
      update()
    }, // +Y
    PerspectiveCamera().apply{
      fov = PI.toFloat() / 2f
      pitch = - PI.toFloat() / 2f
      roll = 0f
      update()
    }, // -Y
    PerspectiveCamera().apply{
      fov = PI.toFloat()/2f
      yaw = PI.toFloat()
      roll = PI.toFloat()
      update()
    }, // +Z
    PerspectiveCamera().apply{      // -Z
      fov = PI.toFloat()/2f
      yaw = 0f
      roll = PI.toFloat()
      update()
    }
  )

  val timeAtFirstFrame = Date().getTime()
  var timeAtLastFrame =  timeAtFirstFrame

  var currentMode = RenderModes.NORMAL
  var currentCameraMode = CameraModes.Helicopter

  init{
    gl.enable(GL.DEPTH_TEST)
  }

  fun resize(gl : WebGL2RenderingContext, canvas : HTMLCanvasElement) {
    gl.viewport(0, 0, canvas.width, canvas.height)
    camera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())
    hudCamera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())

    defaultFramebuffer = DefaultFramebuffer(canvas.width, canvas.height)
    postProcFramebuffer = Framebuffer(gl,1,canvas.width,canvas.height)

    horizontalMinMaxFramebuffer = Framebuffer(gl, 2, canvas.width,canvas.height)
    postProcRollMaterial["rawTexture"]?.set(postProcFramebuffer.targets[0] )
    horizontMaterial["rawTexture"]?.set(postProcFramebuffer.targets[0] )

    verticMaterial["minP"]?.set(horizontalMinMaxFramebuffer.targets[0])
    verticMaterial["maxP"]?.set(horizontalMinMaxFramebuffer.targets[1])

    framebuffers = arrayOf(
      Framebuffer(gl, 1, canvas.width, canvas.height, GL.RGBA32F, GL.RGBA, GL.FLOAT),
      Framebuffer(gl, 1, canvas.width, canvas.height, GL.RGBA32F, GL.RGBA, GL.FLOAT),
      Framebuffer(gl, 1, canvas.width, canvas.height, GL.RGBA32F, GL.RGBA, GL.FLOAT)
    )

    blurMesh.apply {
      this["newFrame"]?.set(framebuffers[0].targets[0])
      this["oldFrame"]?.set(framebuffers[1].targets[0])
    }
    showMesh.apply {
      this["averagedFrame"]?.set(framebuffers[2].targets[0])
    }

    resizeSteeringWheel()
  }

  val clockPos = Vec4(-8f,4f,0f,0f)

  val circlerPos = clockPos

  val selfieOffset = Vec3(Vec3(0f, 10f, 50f))

  val hoodOffset = Vec3(Vec3(0f, 5f, 12f))


  private fun animateBluePoke(delta: Float) {
    val bluePoke = blue
//    if(currentMode == RenderModes.FOCUS){
//      bluePoke.position.set(camera.position + camera.ahead * (focalDistance + FOCUS_ADJUSTMENT))
//      return
//    }
    clockPos.set(clockPos * Mat4().rotate(delta, Vec3(0f, 1f, 0f)))
    circlerPos.set( clockPos)
    bluePoke.position.set(circlerPos)
  }

  private fun preRender(gl: WebGL2RenderingContext, keysPressed: Set<String>){
    val timeAtThisFrame = Date().getTime()
    val dt = (timeAtThisFrame - timeAtLastFrame).toFloat() / 1000.0f
    val t  = (timeAtThisFrame - timeAtFirstFrame).toFloat() / 1000.0f
    timeAtLastFrame = timeAtThisFrame

    if(keysPressed.isNotEmpty()){
      frameCount = 0
    }
    frameCount = frameCount+1

    if("R" in keysPressed){
      city = makeCity(9).apply {
        forEach { it.update() }
      }
    }

    when (currentCameraMode) {
      CameraModes.Helicopter ->{
        camera.position.set(helicopter.position)
        camera.lookAt(helicopter.lookAt)
      }
      CameraModes.Free ->{
        camera.move(dt, keysPressed)
      }
      CameraModes.GTA1 ->{
        camera.position.y = 400f
        camera.position.x = car.position.x
        camera.position.z = car.position.z
        camera.lookAt(car.position)
      }
      CameraModes.Selfie->{
        camera.position.set(car.position + (selfieOffset.xyz1 * Mat4().rotate(car.yaw, Vec3(0f,1f,0f))).xyz)
        camera.lookAt(car.position)
      }
      CameraModes.Hood->{
        val acctualOffset = (hoodOffset.xyz1 * Mat4().rotate(car.yaw, Vec3(0f,1f,0f))).xyz
        camera.position.set(car.position + acctualOffset)
        camera.lookAt((Vec3(0f,0f,100000f).xyz1 * Mat4().rotate(car.yaw, Vec3(0f,1f,0f))).xyz)
      }
    }

    camera.update()



    // clear the screen
    gl.clearColor(0.3f, 0.0f, 0.3f, 1.0f)
    gl.clearDepth(1.0f)

    animateBluePoke(delta = dt)

    val spawn = ArrayList<GameObject>()
    val killList = ArrayList<GameObject>()

    gameObjects.forEach {
      if(!it.move(dt, t, keysPressed, gameObjects , spawn)){
        killList.add(it)
      }
    }
    killList.forEach{ gameObjects.remove(it) }
    spawn.forEach{ gameObjects.add(it) }
    gameObjects.forEach { it.update() }
    updateSteeringWheel()


    blurMesh.apply {
      this["weight"]?.set(1.0f/10f)
    }
  }

  fun edge(gl: WebGL2RenderingContext){
    postProcFramebuffer.bind(gl)

    normal(gl,postProcFramebuffer)

    gl.disable(GL.DEPTH_TEST)
    horizontalMinMaxFramebuffer.bind(gl)
    postProcHorizontMesh.draw()

    defaultFramebuffer.bind(gl)
    edgeMesh.draw()

    gl.enable(GL.DEPTH_TEST)

  }

  fun roll(gl: WebGL2RenderingContext){
    postProcFramebuffer.bind(gl)

    normal(gl,postProcFramebuffer)

    defaultFramebuffer.bind(gl)
    postProcRollMesh.draw()
  }

  fun motionBlur(gl: WebGL2RenderingContext, currentCamera: PerspectiveCamera = camera){
    framebuffers[0].bind(gl)
    normal(gl,framebuffers[0], currentCamera)
    gl.disable(GL.DEPTH_TEST)

    framebuffers[2].bind(gl)
    blurMesh.apply {
      this["newFrame"]?.set(framebuffers[0].targets[0])
      this["oldFrame"]?.set(framebuffers[1].targets[0])
    }
    blurMesh.draw()

    defaultFramebuffer.bind(gl)
    showMesh.apply {
      this["averagedFrame"]?.set(framebuffers[2].targets[0])
    }
    showMesh.draw()
    gl.enable(GL.DEPTH_TEST)

    framebuffers[1] = framebuffers[2].also{
      framebuffers[2] = framebuffers[1]
    }
  }

  fun focus(gl: WebGL2RenderingContext){
    updateConfusedCamera()
    blurMesh.apply {
      this["weight"]?.set(1.0f/frameCount.toFloat())
    }

    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)
    motionBlur(gl, currentCamera = confusedCamera)
  }

  fun updateConfusedCamera() {
    confusedCamera.position.set(camera.position)
    confusedCamera.position += camera.right * App.random.nextFloat()
    confusedCamera.position += camera.up * App.random.nextFloat()
    confusedCamera.lookAt(
      camera.position + camera.ahead * focalDistance)
  }


  fun drawReflectiveMaterial(gl: WebGL2RenderingContext, reflectiveObject: GameObject) {
    for(i in 0 until 6){
      cubeCameras[i].position.set(
        reflectiveObject.position
      ) //közepe jobb lenne
      cubeCameras[i].update()
      framebufferCube.bind(gl, i)
      gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)
      backgroundMesh.draw(cubeCameras[i])
      gameObjects.filter { g -> g != reflectiveObject }.forEach{ it.draw(cubeCameras[i], *lights) }
    }
  }

  fun normal(gl: WebGL2RenderingContext, currentFramebuffer: IFrameBuffer = defaultFramebuffer, currentCamera: PerspectiveCamera = camera){
    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)

    gl.enable(GL.BLEND)
    gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA)

    currentFramebuffer.bind(gl)

    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)

    backgroundMesh.draw(currentCamera)
    gameObjects.forEach { it.draw( currentCamera, *lights ) }

    steeringWheel.draw(hudCamera)
  }

  fun update(gl : WebGL2RenderingContext, keysPressed : Set<String>, timeStamp : Double) {
    for (mode in RenderModes.entries){
      if ((mode.ordinal + 1).toString() in keysPressed ){
        currentMode = mode
      }
    }
    for (mode in CameraModes.entries){
      if ((mode.ordinal + RenderModes.entries.size + 1).toString() in keysPressed ){
        currentCameraMode = mode
      }
    }
    if("W" in keysPressed){
      currentCameraMode = CameraModes.Free
    }

    overlay.innerHTML = """<font color="red", size="16">Shader${currentMode.ordinal + 1}: ${currentMode.name}
                           Camera${currentCameraMode.ordinal + RenderModes.entries.size + 1}: ${currentCameraMode.name}  </font>""".trimMargin()

    preRender(gl,keysPressed)
    when(currentMode){
      RenderModes.NORMAL-> normal(gl)
      RenderModes.EDGE -> edge(gl)
      //RenderModes.ROLL -> roll(gl)
      RenderModes.MOTION_BLUR -> motionBlur(gl)
      //RenderModes.FOCUS -> focus(gl)
    }
  }
}
