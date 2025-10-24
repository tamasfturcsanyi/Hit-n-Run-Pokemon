import gameObjects.Car
import gameObjects.CityBlock
import gameObjects.Helicopter
import gameObjects.Pokemon
import helpers.GeometryStorage
import helpers.MaterialStorage
import helpers.ShaderStorage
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
  MOTION_BLUR,
  FOCUS
}

enum class CameraModes{
  Helicopter,
  GTA1,
  Selfie,
  Hood,
  Free,
  Satellite
}

fun Vec3.outOfBounds(): Boolean {
  return (abs(x) > 200f * MAP_SIZE || abs(z) > 200f * MAP_SIZE )
}

fun Vec3.rotate(yaw:Float): Vec3 {
  return Vec3((this.xyz1 * Mat4().rotate(yaw, Vec3(0f, 1f, 0f))).xyz)
}

const val MAP_SIZE = 9

class Scene (
    val gl : WebGL2RenderingContext,
    val overlay : HTMLDivElement,
    val canvas : HTMLCanvasElement
) : UniformProvider("scene") {

  private lateinit var defaultFramebuffer : DefaultFramebuffer
  private lateinit var postProcFramebuffer: Framebuffer
  private lateinit var horizontalMinMaxFramebuffer: Framebuffer

  private lateinit var framebuffers: Array<Framebuffer>

  private val framebufferCube = FramebufferCube(gl,1,512)
  var frameCount = 0

  private val quadGeometry = TexturedQuadGeometry(gl)
  private val flipQuadGeometry = FlipQuadGeometry(gl)

  private val shaderStorage = ShaderStorage(gl)
  private val materialStorage = MaterialStorage(gl,shaderStorage)
  private val geometryStorage = GeometryStorage(gl)



  private val horizontMinMaxProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsHorizontMinMax)
  private val horizontMaterial = Material(horizontMinMaxProgram)
  private val postProcHorizontMesh = Mesh(horizontMaterial,flipQuadGeometry)

  private val verticalMinMaxProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsVerticMinMax)
  private val verticMaterial = Material(verticalMinMaxProgram)
  private val edgeMesh = Mesh(verticMaterial,flipQuadGeometry)

  private val showMesh = Mesh(Material(Program(gl, shaderStorage.vsQuad, shaderStorage.fsShow)), flipQuadGeometry)

  private val backgroundProgram = Program(gl, shaderStorage.vsQuad, shaderStorage.fsBackground)
  private val backgroundMaterial = Material(backgroundProgram)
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



  private val texturedProgram = Program(gl,shaderStorage.vsTrafo,shaderStorage.fs2DTextured)
  private val texturedMaterial = Material(texturedProgram).apply {
    this["colorTexture"]?.set(Texture2D(gl,"media/steeringWheel.png"))
  }

  private val envmappedProgram = Program(gl,shaderStorage. vsTransform, shaderStorage.fsEnvmapped)
  private val envmappedMaterial = Material(envmappedProgram).apply {
    this["kr"]?.set(Vec3(0.33f, 0.33f, 0.2f))
    this["environment"]?.set(framebufferCube.targets[0])
  }

  private val blurProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsBlur)
  private val blurMesh = Mesh(Material(blurProgram), flipQuadGeometry)

  private val lightPos = Vec4(-1.0f, 1.0f, 0.5f, 0.0f)

  private val gameObjects = ArrayList<GameObject>()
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

  private var city = makeCity(MAP_SIZE)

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
  }

  private val lights = Array<Light>(1) { Light(it) }
  init{
    lights[0].position.set(lightPos.normalize())
    lights[0].powerDensity.set(5.0f, 5.0f, 5.0f)
  }

  val camera = PerspectiveCamera()
  private val hudCamera = OrthoCamera()
  private val confusedCamera = PerspectiveCamera()
  private var focalDistance = 38f



  private val timeAtFirstFrame = Date().getTime()
  private var timeAtLastFrame =  timeAtFirstFrame

  private var currentMode = RenderModes.NORMAL
  private var currentCameraMode = CameraModes.Helicopter

  init{
    gl.enable(GL.DEPTH_TEST)
  }

  var centerX = 500f
  var centerY = 500f

  fun resize(gl : WebGL2RenderingContext, canvas : HTMLCanvasElement) {
    gl.viewport(0, 0, canvas.width, canvas.height)
    camera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())
    confusedCamera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())
    hudCamera.setAspectRatio(canvas.width.toFloat() / canvas.height.toFloat())

    //centerX = hudCamera.windowSize.x /2f
    //centerY = hudCamera.windowSize.y /2f

    defaultFramebuffer = DefaultFramebuffer(canvas.width, canvas.height)
    postProcFramebuffer = Framebuffer(gl,1,canvas.width,canvas.height)

    postProcRollMaterial["rawTexture"]?.set(postProcFramebuffer.targets[0] )
    horizontMaterial["rawTexture"]?.set(postProcFramebuffer.targets[0] )
    horizontalMinMaxFramebuffer = Framebuffer(gl, 2, canvas.width,canvas.height)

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
      this["weight"]?.set(1.0f/10f)
    }
    showMesh.apply {
      this["averagedFrame"]?.set(framebuffers[2].targets[0])
    }

    resizeSteeringWheel()
  }


  private val selfieOffset = Vec3(Vec3(0f, 10f, 50f))

  private val hoodOffset = Vec3(Vec3(0f, 5f, 12f))

  var lastTouched = timeAtFirstFrame

  private fun logic(gl: WebGL2RenderingContext, keysPressed: Set<String>){
    val timeAtThisFrame = Date().getTime()
    val dt = (timeAtThisFrame - timeAtLastFrame).toFloat() / 1000.0f
    val t  = (timeAtThisFrame - timeAtFirstFrame).toFloat() / 1000.0f
    timeAtLastFrame = timeAtThisFrame

    if(keysPressed.isNotEmpty()){
      frameCount = 0
      lastTouched = timeAtThisFrame
    }
    updateCamera(dt, keysPressed)

    // clear the screen
    gl.clearColor(0.3f, 0.0f, 0.3f, 1.0f)
    gl.clearDepth(1.0f)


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

    if(car.getPosition().outOfBounds() || helicopter.getPosition().outOfBounds()){
      car.position.set(0f,6f,0f)
      car.velocity = 0f
      helicopter.reset()
    }
  }

  private fun updateCamera(dt: Float, keysPressed: Set<String>) {
    frameCount += 1

    when (currentCameraMode) {
      CameraModes.Helicopter -> {
        camera.position.set(helicopter.position)
        camera.lookAt(helicopter.lookAt)
      }

      CameraModes.Free -> {
        camera.move(dt, keysPressed)
      }

      CameraModes.GTA1 -> {
        camera.position.y = 400f
        camera.position.x = car.position.x
        camera.position.z = car.position.z
        camera.lookAt(car.position)
      }

      CameraModes.Selfie -> {
        camera.position.set(car.position + selfieOffset.rotate(car.yaw))
        camera.lookAt(car.position)
      }

      CameraModes.Hood -> {
        hoodOffset.z = 12 + max(car.velocity / 30f, 0f)
        val actualOffset = hoodOffset.rotate(car.yaw)
        camera.position.set(car.position + actualOffset)
        camera.lookAt(Vec3(0f, 0f, 100000f).rotate(car.yaw))
      }

      CameraModes.Satellite -> {
        camera.position.y = 400f * MAP_SIZE
        camera.position.x = 0f
        camera.position.z = 0f
        camera.lookAt(Vec3(0f, -1f, 0f))
      }
      }

    camera.update()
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

  val postProcRollProgram = Program(gl,shaderStorage.vsQuad,shaderStorage.fsRoll)
  val postProcRollMaterial = Material(postProcRollProgram)
  val postProcRollMesh = Mesh(postProcRollMaterial, flipQuadGeometry)
  private fun roll(gl: WebGL2RenderingContext){
    postProcFramebuffer.bind(gl)

    normal(gl,postProcFramebuffer)

    defaultFramebuffer.bind(gl)
    postProcRollMesh.draw()
  }

  private fun motionBlur(gl: WebGL2RenderingContext, currentCamera: PerspectiveCamera = camera){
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

  private fun updateConfusedCamera() {
    confusedCamera.position.set(camera.position)
    confusedCamera.position += camera.right * App.random.nextFloat()
    confusedCamera.position += camera.up * App.random.nextFloat()
    confusedCamera.lookAt(
      camera.position + camera.ahead * focalDistance)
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

  private val titleHTML = """
  <!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Hit &amp; Run: Pokémon — Title Screen</title>
  <style>
    @import url('https://fonts.googleapis.com/css2?family=Press+Start+2P&display=swap');

    body {
      margin: 0;
      height: 100vh;
      background: radial-gradient(circle at center, #b32d2d 0%, #5c1a1a 80%);
      overflow: hidden;
      font-family: 'Press Start 2P', monospace;
      color: #fff;
    }

    /* Low-poly animated red background */
    .lowpoly {
      position: fixed;
      inset: 0;
      background:
        linear-gradient(135deg, #7a1c1c 25%, transparent 25%) -25px 0,
        linear-gradient(225deg, #7a1c1c 25%, transparent 25%) -25px 0,
        linear-gradient(315deg, #7a1c1c 25%, transparent 25%),
        linear-gradient(45deg, #7a1c1c 25%, transparent 25%);
      background-size: 100px 100px;
      background-color: #5c1a1a;
      opacity: 0.25;
      animation: moveBG 15s linear infinite;
      z-index: 0;
    }

    @keyframes moveBG {
      from { background-position: 0 0, 0 0, 0 0, 0 0; }
      to { background-position: 100px 100px, 100px 100px, 100px 100px, 100px 100px; }
    }

    /* Centered absolute container */
    .title-container {
      position: absolute;
      left: 50%;
      top: 50%;
      transform: translate(-50%, -50%);
      text-align: center;
      z-index: 1;
    }

    h1 {
      font-size: 2.4rem;
      color: #ff4444;
      text-shadow: 4px 4px #000;
      letter-spacing: 4px;
      animation: glow 2s ease-in-out infinite alternate;
      margin-bottom: 20px;
    }

    @keyframes glow {
      from { text-shadow: 0 0 10px #ff3333, 0 0 25px #ff5555, 0 0 40px #ff7777; }
      to { text-shadow: 0 0 20px #ff9999, 0 0 40px #ff6666, 0 0 60px #ff3333; }
    }

    .subtitle {
      color: #ffcc99;
      font-size: 1rem;
      text-shadow: 2px 2px #000;
      margin-top: 10px;
      opacity: 0.9;
    }

    .hint {
      font-size: 0.9rem;
      color: #fff;
      text-shadow: 2px 2px #000;
      margin-top: 60px;
      animation: blink 1.2s infinite alternate;
      line-height: 2;
    }

    @keyframes blink {
      from { opacity: 0.3; }
      to { opacity: 1; }
    }

    .key {
      display: inline-block;
      background: linear-gradient(145deg, #ff6666, #cc3333);
      color: #000;
      border-radius: 10px;
      padding: 10px 14px;
      margin: 0 6px;
      box-shadow: 3px 3px #000;
      text-shadow: none;
      font-size: 1rem;
    }
  </style>
</head>
<body>
  <div class="lowpoly"></div>

  <!-- You can dynamically replace left/top in this container: -->
  <div class="title-container" style="position:absolute; left:${centerX.toInt()}px; top:${centerY.toInt()}px; transform:translate(-50%, -50%);">
    <h1>Hit &amp; Run: Pokémon</h1>
    <div class="subtitle">by Turcsányi Tamás</div>

    <div class="hint">
      Press <span class="key">↑</span><span class="key">↓</span><span class="key">←</span><span class="key">→</span> to start<br>
      Press <span class="key">H</span> for more information
    </div>
  </div>
</body>
</html>


  """.trimIndent()

  private val helpHTML = """
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Hit &amp; Run: Pokémon — Controls</title>
  <style>
    @import url('https://fonts.googleapis.com/css2?family=Press+Start+2P&display=swap');

    body {
      font-family: 'Press Start 2P', monospace;
      background: linear-gradient(135deg, #5c1a1a, #b32d2d);
      margin: 0;
      padding: 0;
      color: #f8f8f8;
      text-shadow: 1px 1px #000;
    }

    .polygon-bg {
      position: fixed;
      inset: 0;
      background:
        polygon(0 0, 100% 0, 100% 30%, 0 60%) #732020,
        linear-gradient(135deg, #661a1a, #3d0e0e);
      background-blend-mode: multiply;
    }

    .container {
      max-width: 800px;
      background: rgba(40, 20, 20, 0.8);
      margin: 60px auto;
      padding: 40px;
      border-radius: 12px;
      box-shadow: 0 6px 24px rgba(0, 0, 0, 0.5);
      border: 2px solid #ff6666;
      position: relative;
    }

    h1 {
      text-align: center;
      color: #ff6666;
      margin-bottom: 32px;
      font-size: 1rem;
      letter-spacing: 1px;
    }

    h2 {
      color: #ffcc00;
      margin: 8px 0;
      font-size: 0.8rem;
    }

    .control {
      background: rgba(255, 255, 255, 0.05);
      border-left: 4px solid #ff6666;
      padding: 16px 20px;
      margin-bottom: 18px;
      border-radius: 4px;
    }

    .key {
      display: inline-block;
      padding: 6px 10px;
      border-radius: 6px;
      background: linear-gradient(145deg, #ff6666, #cc3333);
      color: #000;
      font-weight: bold;
      font-size: 0.7rem;
      margin-right: 6px;
      box-shadow: 2px 2px #000;
      text-shadow: none;
    }

    ul {
      margin: 8px 0 0 1.25rem;
      padding: 0;
      list-style-type: none;
    }

    li {
      margin: 6px 0;
      font-size: 0.7rem;
      color: #e0e0e0;
    }

    .note {
      color: #ccc;
      font-size: 0.65rem;
      margin-top: 4px;
    }

    footer {
      text-align: center;
      margin-top: 32px;
      color: #ff9999;
      font-size: 0.6rem;
      opacity: 0.8;
    }

    .container::before {
      content: '';
      position: absolute;
      inset: 0;
      background: repeating-linear-gradient(
        45deg,
        transparent,
        transparent 10px,
        rgba(255,255,255,0.05) 10px,
        rgba(255,255,255,0.05) 20px
      );
      z-index: -1;
    }
  </style>
</head>
<body>
  <div class="polygon-bg"></div>

  <div class="container">
    <h1>Controls</h1>

    <div class="control">
      <h2><span class="key">H</span> Help</h2>
      <p class="note">Displays the help window.</p>
    </div>

    <div class="control">
      <h2><span class="key">C</span> Camera</h2>
      <p class="note">Switches between camera presets. Use number keys to select a preset.</p>
    </div>

    <div class="control">
      <h2><span class="key">M</span> Shader</h2>
      <p class="note">Cycles through shaders. Use number keys to select a shader.</p>
    </div>

    <div class="control">
      <h2>Arrow Keys</h2>
      <ul>
        <li><span class="key">↑</span> Accelerate</li>
        <li><span class="key">↓</span> Reverse</li>
        <li><span class="key">←</span> Steer left</li>
        <li><span class="key">→</span> Steer right</li>
      </ul>
    </div>

    <div class="control">
      <h2><span class="key">SPACE</span> Steering Lock</h2>
      <p class="note">Prevents the steering wheel from returning to center (locks current steering position).</p>
    </div>

    <div class="control">
      <h2>Free Camera Mode</h2>
      <ul>
        <li><span class="key">W</span> / <span class="key">A</span> / <span class="key">S</span> / <span class="key">D</span>: move camera forward / left / back / right</li>
        <li><span class="key">E</span> / <span class="key">Q</span>: move camera up / down</li>
        <li><span class="key">Mouse (hold)</span>: look around (look-at)</li>
        <li><span class="key">Shift</span>: faster camera movement</li>
      </ul>
    </div>
  </div>

  <footer>Hit &amp; Run: Pokémon — Controls</footer>
</body>
</html>


  """.trimIndent()


  fun update(gl : WebGL2RenderingContext, keysPressed : Set<String>, timeStamp : Double) {
    if("H" in keysPressed){
      overlay.innerHTML = helpHTML
    } else if("C" in keysPressed){
      changeCameraModes(keysPressed)
    }else if("M" in keysPressed){
      changeRenderModes(keysPressed)
    }else if(lastTouched-timeAtLastFrame > 10f || true) {
      overlay.innerHTML = titleHTML
    }else{
      val text = if(Pokemon.nDied != Pokemon.count && Pokemon.count != 0)  "${Pokemon.nDied}/${Pokemon.count}" else "Caught Them All!"
      overlay.innerHTML = """<font color="red", size="32"> $text"""
    }


    logic(gl,keysPressed)
    when(currentMode){
      RenderModes.NORMAL-> normal(gl)
      RenderModes.EDGE -> edge(gl)
      RenderModes.ROLL -> roll(gl)
      RenderModes.MOTION_BLUR -> motionBlur(gl)
      RenderModes.FOCUS -> focus(gl)
    }
  }

  private fun changeCameraModes(keysPressed: Set<String>) {
    var html = """<font color="white", size="64"><p>Cameras:</p>"""

    val red = """ style="color: red;" """


    for (mode in CameraModes.entries) {
      val pharagraph = """ <p ${if(mode == currentCameraMode) red else ""} >${mode.ordinal + 1}: ${mode.name}</p> """
      html += pharagraph
      if ((mode.ordinal + 1).toString() in keysPressed) {
        currentCameraMode = mode
      }
    }

    overlay.innerHTML = html
  }

  private fun changeRenderModes(keysPressed: Set<String>) {
    var html = """<font color="white", size="64"><p>Shaders:</p>"""

    val red = """ style="color: red;" """

    for (mode in RenderModes.entries) {
      val pharagraph = """ <p ${if(mode == currentMode) red else ""} >${mode.ordinal + 1}: ${mode.name}</p> """
      html += pharagraph
      if ((mode.ordinal + 1).toString() in keysPressed) {
        currentMode = mode
      }
    }

    overlay.innerHTML = html
  }


}
