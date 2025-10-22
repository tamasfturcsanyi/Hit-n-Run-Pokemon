import gameObjects.Car
import gameObjects.Helicopter
import org.khronos.webgl.WebGLRenderingContext
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLDivElement
import org.khronos.webgl.WebGLRenderingContext as GL
import vision.gears.webglmath.*
import kotlin.js.Date
import kotlin.math.*
import kotlin.random.Random


enum class RenderModes{
  NORMAL,
  ROLL,
  EDGE,
  MOTION_BLUR,
  FOCUS
}

enum class CameraModes{
  Helicopter,
  Free,
  Satellite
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

  val vsQuad = Shader(gl, GL.VERTEX_SHADER, "quad-vs.glsl")
  val fsBackground = Shader(gl, GL.FRAGMENT_SHADER, "background-fs.glsl")

  val fsShow = Shader(gl, GL.FRAGMENT_SHADER, "show-fs.glsl")

  val quadGeometry = TexturedQuadGeometry(gl)
  val flipQuadGeometry = FlipQuadGeometry(gl)
  val fsRoll = Shader(gl,GL.FRAGMENT_SHADER, "roll-fs.glsl")
  val fsHorizontMinMax = Shader(gl,GL.FRAGMENT_SHADER, "minmax_horiz-fs.glsl")
  val fsVerticMinMax = Shader(gl,GL.FRAGMENT_SHADER, "minmax_vertic-fs.glsl")

  val postProcRollProgram = Program(gl,vsQuad,fsRoll)
  val postProcRollMaterial = Material(postProcRollProgram)
  val postProcRollMesh = Mesh(postProcRollMaterial, flipQuadGeometry)

  val horizontMinMaxProgram = Program(gl,vsQuad,fsHorizontMinMax)
  val horizontMaterial = Material(horizontMinMaxProgram)
  val postProcHorizontMesh = Mesh(horizontMaterial,flipQuadGeometry)

  val verticalMinMaxProgram = Program(gl,vsQuad,fsVerticMinMax)
  val verticMaterial = Material(verticalMinMaxProgram)
  val edgeMesh = Mesh(verticMaterial,flipQuadGeometry)

  val showMesh = Mesh(Material(Program(gl, vsQuad, fsShow)), flipQuadGeometry)

  val backgroundProgram = Program(gl, vsQuad, fsBackground)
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

  val jsonLoader = JsonLoader()
  val exhibitGeometries = jsonLoader.loadGeometries(gl, "media/json/slowpoke/Slowpoke.json")
  val sphereGeometry = jsonLoader.loadGeometries(gl, "media/json/sphere.json")
  val balloonGeometry = jsonLoader.loadGeometries(gl, "media/json/balloon.json")
  val treeGeometry = jsonLoader.loadGeometries(gl, "media/json/tree.json")
  val smoothTreeGeometry = jsonLoader.loadGeometries(gl, "media/json/smoothtree.json")

  val poke = jsonLoader.loadMeshes(gl,"media/json/slowpoke/Slowpoke.json",
    makePokeMaterial(),
    makePokeEyeMaterial())

  val vsTransform = Shader(gl, GL.VERTEX_SHADER, "transform-vs.glsl")
  val fsPhong = Shader(gl, GL.FRAGMENT_SHADER, "phong-fs.glsl")
  val phongProgram = Program(gl, vsTransform, fsPhong)
  val phongMaterial = Material(phongProgram).apply {
    this["kd"]?.set(Vec3(0.6f, 0.2f, 0.1f))
    this["ks"]?.set(Vec3(1f, 1f, 1f))
    this["shininess"]?.set(15f)
  }

  val phongMaterial2 = Material(phongProgram).apply {
    this["kd"]?.set(Vec3(0.1f, 0.2f, 0.6f))
    this["ks"]?.set(Vec3(1f, 1f, 1f))
    this["shininess"]?.set(15f)
  }



  val vsTrafo = Shader(gl,GL.VERTEX_SHADER, "trafo-vs.glsl")

  val fs2DTextured = Shader(gl, GL.FRAGMENT_SHADER, "2Dtextured-fs.glsl")
  val fsTextured = Shader(gl, GL.FRAGMENT_SHADER, "textured-fs.glsl")
  val texturedProgram = Program(gl,vsTrafo,fs2DTextured)
  val texturedMaterial = Material(texturedProgram).apply {
    this["colorTexture"]?.set(Texture2D(gl,"media/steeringWheel.png"))
  }

  val fsEnvmapped = Shader(gl, GL.FRAGMENT_SHADER, "envmapped-fs.glsl")
  val envmappedProgram = Program(gl, vsTransform, fsEnvmapped)
  val envmappedMaterial = Material(envmappedProgram).apply {
    this["kr"]?.set(Vec3(0.33f, 0.33f, 0.2f))
    this["environment"]?.set(framebufferCube.targets[0])
  }

  val fsBlur = Shader(gl,GL.FRAGMENT_SHADER,"blur-fs.glsl")
  val blurProgram = Program(gl,vsQuad,fsBlur)
  val blurMesh = Mesh(Material(blurProgram), flipQuadGeometry)

  val lightPos = Vec4(-1.0f, 1.0f, 0.5f, 0.0f)

  fun makeCar(): Car {
      return Car(gl)
  }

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

  private fun makeTreeMaterial(): Material {

    val fsTexturedPhong = Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured_phong-fs.glsl")
    val vsTransform = Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "transform-vs.glsl")
    val texturedPhongProgram = Program(gl,vsTransform,fsTexturedPhong)

    val treeMaterial = Material(texturedPhongProgram).apply {
      this["colorTexture"]?.set(Texture2D(gl,"media/json/tree.png"))
      this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
      this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
      this["shininess"]?.set(100f)
    }

    return treeMaterial
  }

  private fun makePokeMaterial():Material {

    val fsTexturedPhong = Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured_phong-fs.glsl")
    val vsTransform = Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "transform-vs.glsl")
    val texturedPhongProgram = Program(gl,vsTransform,fsTexturedPhong)

    val pokeMaterial = Material(texturedPhongProgram).apply {
      this["colorTexture"]?.set(Texture2D(gl,"media/json/slowpoke/YadonDh.png"))
      this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
      this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
      this["shininess"]?.set(100f)
    }

    return pokeMaterial
  }

  private fun makePokeEyeMaterial():Material {

    val fsTexturedPhong = Shader(gl, WebGLRenderingContext.FRAGMENT_SHADER, "textured_phong-fs.glsl")
    val vsTransform = Shader(gl, WebGLRenderingContext.VERTEX_SHADER, "transform-vs.glsl")
    val texturedPhongProgram = Program(gl,vsTransform,fsTexturedPhong)

    val pokeMaterial = Material(texturedPhongProgram).apply {
      this["colorTexture"]?.set(Texture2D(gl,"media/json/slowpoke/YadonEyeDh.png"))
      this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
      this["ks"]?.set(Vec3(0.01f, .01f, 0.01f))
      this["shininess"]?.set(100f)
    }

    return pokeMaterial
  }

  val gameObjects = ArrayList<GameObject>()
  private val car = makeCar()
  private val helicopter = Helicopter(car)
  private val tree = GameObject(*treeGeometry.map { Mesh(makeTreeMaterial(), it) }.toTypedArray())
  private val smoothTree = GameObject(*smoothTreeGeometry.map { Mesh(makeTreeMaterial(), it) }.toTypedArray())
  init {
      smoothTree.position.y = 3f
  }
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

  init {
    gameObjects += car
    gameObjects += helicopter
    //gameObjects += tree
    gameObjects += smoothTree
    gameObjects.add(
      GameObject(*balloonGeometry.map { Mesh(phongMaterial2, it) }.toTypedArray()).apply {
        position.set(50f,100f,30f,1f)
      }
    )


    gameObjects.add(GameObject(*sphereGeometry.map { Mesh(envmappedMaterial, it) }.toTypedArray()).apply {
      position.set(lightPos * 100f)
    })
    val radius = 27f
    for (i in 0 until 5) {
      gameObjects += GameObject(*exhibitGeometries.map { Mesh(phongMaterial, it) }.toTypedArray()).apply{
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

  private fun makeInfinitePane(): GameObject {
    val vsPane = Shader(gl, GL.VERTEX_SHADER, "pane-vs.glsl")
    val paneTexture2D = Texture2D(gl,"media/square_city_road.jpg")
    val paneProgram = Program(gl,vsPane,fsTextured)
    val paneMaterial = Material(paneProgram).apply {
      this["colorTexture"]?.set( paneTexture2D )
    }
    val paneGeometry = InfinitePane(gl)
    val paneMesh = Mesh(paneMaterial,paneGeometry )

    return GameObject(paneMesh)
  }

  private fun makeQuad(size:Float): GameObject {
    val paneTexture2D = Texture2D(gl,"media/square_city_road.jpg")

    val paneProgram = Program(gl,vsTransform,fsTextured)
    val paneMaterial = Material(paneProgram).apply {
      this["colorTexture"]?.set( paneTexture2D )
    }
    //val infinitePane = InfinitePane(gl)
    val paneGeometry = TexturedQuadGeometry(gl)
    val paneMesh = Mesh(paneMaterial,paneGeometry )

    val pane = GameObject(paneMesh)
      pane.pitch += PI.toFloat()/2
      pane.position.y = size/2f
      pane.scale.set(size,size,size)
    return pane
  }

  init {
    //gameObjects.add(makeQuad(250f))
    gameObjects.add(makeInfinitePane())
  }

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

  private fun animateBluePoke(delta: Float) {
    val bluePoke = blue
    if(currentMode == RenderModes.FOCUS){
      bluePoke.position.set(camera.position + camera.ahead * (focalDistance + FOCUS_ADJUSTMENT))
      return
    }
    clockPos.set(clockPos * Mat4().rotate(delta, Vec3(0f, 1f, 0f)))
    circlerPos.set( clockPos)
    bluePoke.position.set(circlerPos)
  }

  val offset = Vec3(0f, 20f, -50f)

  private fun preRender(gl: WebGL2RenderingContext, keysPressed: Set<String>){
    val timeAtThisFrame = Date().getTime()
    val dt = (timeAtThisFrame - timeAtLastFrame).toFloat() / 1000.0f
    val t  = (timeAtThisFrame - timeAtFirstFrame).toFloat() / 1000.0f
    timeAtLastFrame = timeAtThisFrame

    if(keysPressed.isNotEmpty()){
      frameCount = 0
    }
    frameCount = frameCount+1

    when (currentCameraMode) {
      CameraModes.Helicopter ->{
        camera.position.set(helicopter.position)
        camera.lookAt(helicopter.lookAt)
      }
      CameraModes.Free ->{
        camera.move(dt, keysPressed)
      }
      CameraModes.Satellite ->{
        camera.position.y = 400f
        camera.position.x = 0f
        camera.position.z = 0f
        camera.lookAt(Vec3.zeros.clone())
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
      if(!it.move(dt, t, keysPressed, gameObjects, spawn)){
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
    confusedCamera.position += camera.right * Random.nextFloat()
    confusedCamera.position += camera.up * Random.nextFloat()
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
      if ((mode.ordinal + 6).toString() in keysPressed ){
        currentCameraMode = mode
      }
    }
    overlay.innerHTML = """<font color="red", size="16">Shader${currentMode.ordinal + 1}: ${currentMode.name}
                           Camera${currentCameraMode.ordinal + 6}: ${currentCameraMode.name}  </font>""".trimMargin()

    preRender(gl,keysPressed)
    when(currentMode){
      RenderModes.NORMAL-> normal(gl)
      RenderModes.EDGE -> edge(gl)
      RenderModes.ROLL -> roll(gl)
      RenderModes.MOTION_BLUR -> motionBlur(gl)
      RenderModes.FOCUS -> focus(gl)
    }
  }
}
