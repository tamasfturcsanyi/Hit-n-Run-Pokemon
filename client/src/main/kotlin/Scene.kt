import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLDivElement
import org.khronos.webgl.WebGLRenderingContext as GL
import vision.gears.webglmath.*
import kotlin.js.Date
import kotlin.math.*


enum class RenderModes{
  NORMAL,
  ROLL,
  EDGE,
  REFLECTIVE,
}

class Scene (
  val gl : WebGL2RenderingContext,
  val overlay : HTMLDivElement,
  val canvas : HTMLCanvasElement) : UniformProvider("scene") {

  lateinit var defaultFramebuffer : DefaultFramebuffer
  lateinit var postProcFramebuffer: Framebuffer
  lateinit var horizontalMinMaxFramebuffer: Framebuffer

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
  val skyCubeTexture = TextureCube(gl,
      "media/posx512.jpg", "media/negx512.jpg",
      "media/posy512.jpg", "media/negy512.jpg",
      "media/posz512.jpg", "media/negz512.jpg"
    )
  init {
    backgroundMaterial["envTexture"]?.set( skyCubeTexture )
  }
  val backgroundMesh = Mesh(backgroundMaterial, quadGeometry)

  val jsonLoader = JsonLoader()
  val exhibitGeometries = jsonLoader.loadGeometries(gl, "media/slowpoke/Slowpoke.json")

  val vsTransform = Shader(gl, GL.VERTEX_SHADER, "transform-vs.glsl")
  val fsPhong = Shader(gl, GL.FRAGMENT_SHADER, "phong-fs.glsl")
  val phongProgram = Program(gl, vsTransform, fsPhong)
  val phongMaterial = Material(phongProgram).apply {
    this["kd"]?.set(Vec3(0.6f, 0.2f, 0.1f))
    this["ks"]?.set(Vec3(1f, 1f, 1f))
    this["shininess"]?.set(15f)
  }

  val fsEnvmapped = Shader(gl, GL.FRAGMENT_SHADER, "envmapped-fs.glsl")
  val envmappedProgram = Program(gl, vsTransform, fsEnvmapped)
  val envmappedMaterial = Material(envmappedProgram).apply {
    this["kr"]?.set(Vec3(0.33f, 0.33f, 0.2f))
    this["environment"]?.set(framebufferCube.targets[0])
    //LABTODO: use rendered cube map
  }

  val gameObjects = ArrayList<GameObject>()
  init {
    gameObjects.add(GameObject(*exhibitGeometries.map { Mesh(envmappedMaterial, it) }.toTypedArray()))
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
  }

  val lights = Array<Light>(1) { Light(it) }
  init{
    lights[0].position.set(1.0f, 1.0f, 1.0f, 0.0f).normalize()
    lights[0].powerDensity.set(5.0f, 5.0f, 5.0f)
  }

  val camera = PerspectiveCamera()
  val confusedCamera = PerspectiveCamera()  
  var focalDistance = 15f


  /*
  *      PI/2
  *
  *  PI ------0
  *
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
      roll = PI.toFloat()
      update()
    }, // +Y
    PerspectiveCamera().apply{
      fov = PI.toFloat() / 2f
      pitch = - PI.toFloat() / 2f
      roll = PI.toFloat()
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

  var currentMode = RenderModes.REFLECTIVE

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
    // LABTODO: fameBufferCube
  }

  fun normal(gl: WebGL2RenderingContext){
    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)

    backgroundMesh.draw(camera)
    gameObjects.forEach { it.draw( camera, *lights ) }
  }

  fun edge(gl: WebGL2RenderingContext){
    postProcFramebuffer.bind(gl)

    reflective(gl,postProcFramebuffer)

    gl.disable(GL.DEPTH_TEST)
    horizontalMinMaxFramebuffer.bind(gl)
    postProcHorizontMesh.draw()

    defaultFramebuffer.bind(gl)
    edgeMesh.draw()

    gl.enable(GL.DEPTH_TEST)

  }

  fun roll(gl: WebGL2RenderingContext){
    postProcFramebuffer.bind(gl)

    reflective(gl,postProcFramebuffer)

    defaultFramebuffer.bind(gl)
    postProcRollMesh.draw()
  }

  fun reflective(gl: WebGL2RenderingContext, currentFramebuffer: IFrameBuffer = defaultFramebuffer){
    gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)
    for(i in 0 until 6){
      cubeCameras[i].position.set(
        gameObjects[0].position) //közepe jobb lenne
      cubeCameras[i].update()
      framebufferCube.bind(gl, i)
      gl.clear(GL.COLOR_BUFFER_BIT or GL.DEPTH_BUFFER_BIT)
      backgroundMesh.draw(cubeCameras[i])
      gameObjects.drop(1).forEach{ it.draw(cubeCameras[i], *lights) }
    }

    currentFramebuffer.bind(gl)

    normal(gl)
  }

  fun preRender(gl: WebGL2RenderingContext, keysPressed: Set<String>, timeStamp: Double){
    val timeAtThisFrame = Date().getTime()
    val dt = (timeAtThisFrame - timeAtLastFrame).toFloat() / 1000.0f
    val t  = (timeAtThisFrame - timeAtFirstFrame).toFloat() / 1000.0f
    timeAtLastFrame = timeAtThisFrame

    if(!keysPressed.isEmpty()){
      frameCount = 0
    }
    frameCount = frameCount+1
    camera.move(dt, keysPressed)

    if("LEFT" in keysPressed){
      gameObjects[0].position.x += dt * 10.0f
    }
    if("RIGHT" in keysPressed){
      gameObjects[0].position.x -= dt * 10.0f
    }
    if("UP" in keysPressed){
      gameObjects[0].position.y += dt * 10.0f
    }
    if("DOWN" in keysPressed){
      gameObjects[0].position.y -= dt * 10.0f
    }

    // LABTODO: render to cube maps

    // clear the screen
    gl.clearColor(0.3f, 0.0f, 0.3f, 1.0f)
    gl.clearDepth(1.0f)

    animateLight(delta = dt)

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


  }

  val clockPos = Vec4(-8f,4f,0f,0f)

  val circlerPos = clockPos

  private fun animateLight(delta: Float) {
    clockPos.set(clockPos * Mat4().rotate(delta, Vec3(0f, 1f, 0f)))

    circlerPos.set( clockPos)


    gameObjects[1].position.set(circlerPos)
  }

  @Suppress("UNUSED_PARAMETER")
  fun update(gl : WebGL2RenderingContext, keysPressed : Set<String>, timeStamp : Double) {
    if ("1" in keysPressed) {
      currentMode = RenderModes.NORMAL
    }
    if ("2" in keysPressed) {
      currentMode = RenderModes.ROLL
    }
    if ("3" in keysPressed) {
      currentMode = RenderModes.EDGE
    }
    if("4" in keysPressed) {
      currentMode = RenderModes.REFLECTIVE
    }

    preRender(gl,keysPressed,timeStamp)
    when(currentMode){
      RenderModes.NORMAL-> normal(gl)
      RenderModes.EDGE -> edge(gl)
      RenderModes.ROLL -> roll(gl)
      RenderModes.REFLECTIVE -> reflective(gl)
    }
  }
}
