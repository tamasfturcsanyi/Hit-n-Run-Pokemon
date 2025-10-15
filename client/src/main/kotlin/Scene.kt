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

private const val FOCUS_ADJUSTMENT = 5.5f

class Scene (
    val gl : WebGL2RenderingContext,
    val overlay : HTMLDivElement,
    val canvas : HTMLCanvasElement
) : UniformProvider("scene") {

  lateinit var defaultFramebuffer : DefaultFramebuffer
  lateinit var postProcFramebuffer: Framebuffer
  lateinit var horizontalMinMaxFramebuffer: Framebuffer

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
  val chassisGeometry = jsonLoader.loadGeometries(gl, "media/json/chevy/chassis.json")
  val wheelGeometry = jsonLoader.loadGeometries(gl,"media/json/chevy/wheel.json")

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

  val fsTexturedPhong = Shader(gl, GL.FRAGMENT_SHADER, "textured_phong-fs.glsl")
  val texturedPhonProgram = Program(gl,vsTransform,fsTexturedPhong)


  val texturedPhongMaterial = Material(texturedPhonProgram).apply {
    this["colorTexture"]?.set(Texture2D(gl,"media/json/chevy/chevy.png"))
    this["kd"]?.set(Vec3(0.3f, 0.3f, 0.3f))
    this["ks"]?.set(Vec3(0.1f, .1f, 0.1f))
    this["shininess"]?.set(50f)
  }


  val fsTextured = Shader(gl, GL.FRAGMENT_SHADER, "textured-fs.glsl")
  val texturedProgram = Program(gl,vsTransform,fsTextured)
  val texturedMaterial = Material(texturedProgram).apply {
    this["colorTexture"]?.set(Texture2D(gl,"media/json/chevy/chevy.png"))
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

  fun makeCar(): Array<GameObject> {
    val body = GameObject(*chassisGeometry.map { Mesh(texturedPhongMaterial, it) }.toTypedArray())
    return arrayOf(
      body,

      GameObject(*wheelGeometry.map { Mesh(texturedPhongMaterial, it) }.toTypedArray()).apply {
        this.parent = body
        position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
        move = makeSpin(this)
      },
      GameObject(*wheelGeometry.map { Mesh(texturedPhongMaterial, it) }.toTypedArray()).apply {
        this.parent = body
        move = makeSpin(this)
        position.set(wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
      },
      GameObject(*wheelGeometry.map { Mesh(texturedPhongMaterial, it) }.toTypedArray()).apply {
        this.parent = body
        position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZFront,1f)
        move = makeSpin(this)
        roll = PI.toFloat()
      },
      GameObject(*wheelGeometry.map { Mesh(texturedPhongMaterial, it) }.toTypedArray()).apply {
        this.parent = body
        position.set(-wheelOffsetX,wheelOffsetY,wheelOffsetZBack,1f)
        move = makeSpin(this)
        roll = PI.toFloat()
      }
    )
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
  val wheelOffsetX = 7f
  val wheelOffsetY = -3f
  val wheelOffsetZFront = 14f
  val wheelOffsetZBack = -11f


  val gameObjects = ArrayList<GameObject>()
  init {
    gameObjects += makeCar()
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

    gameObjects += GameObject(*exhibitGeometries.map { Mesh(phongMaterial2, it) }.toTypedArray())
  }

  val lights = Array<Light>(1) { Light(it) }
  init{
    lights[0].position.set(lightPos.normalize())
    lights[0].powerDensity.set(5.0f, 5.0f, 5.0f)
  }

  val camera = PerspectiveCamera()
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

  init{
    gl.enable(GL.DEPTH_TEST)
  }

  fun resize(gl : WebGL2RenderingContext, canvas : HTMLCanvasElement) {
    gl.viewport(0, 0, canvas.width, canvas.height)
    camera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())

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
  }

  val clockPos = Vec4(-8f,4f,0f,0f)

  val circlerPos = clockPos

  private fun animateBluePoke(delta: Float) {
    val bluePoke = gameObjects.last()
    if(currentMode == RenderModes.FOCUS){
      bluePoke.position.set(camera.position + camera.ahead * (focalDistance + FOCUS_ADJUSTMENT))
      return
    }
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
    camera.move(dt, keysPressed)

    val forward = (Vec4(0f,0f,1f,1f) * Mat4().rotate(gameObjects[0].yaw, Vec3(0f,1f,0f))).xyz

    if("LEFT" in keysPressed){
      gameObjects[0].yaw += dt
    }
    if("RIGHT" in keysPressed){
      gameObjects[0].yaw -= dt
    }
    if("UP" in keysPressed){
      gameObjects[0].position += forward * dt * 30.0f
    }
    if("DOWN" in keysPressed){
      gameObjects[0].position -= forward * dt * 30.0f
    }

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
    //drawReflectiveMaterial(gl,gameObjects[0])
    drawReflectiveMaterial(gl,gameObjects[0])

    currentFramebuffer.bind(gl)

    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)

    backgroundMesh.draw(currentCamera)
    gameObjects.forEach { it.draw( currentCamera, *lights ) }
  }

  fun update(gl : WebGL2RenderingContext, keysPressed : Set<String>, timeStamp : Double) {
    for (mode in RenderModes.entries){
      if ((mode.ordinal + 1).toString() in keysPressed ){
        currentMode = mode
      }
    }
    overlay.innerHTML = """<font color="red", size="32">${currentMode.ordinal + 1}: ${currentMode.name}</font>"""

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
