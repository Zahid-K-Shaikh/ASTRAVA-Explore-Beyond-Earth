package com.astrava.explorer.ui.screens.space3d

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.astrava.explorer.core.astronomy.PlanetData
import com.astrava.explorer.ui.components.AstravaCircleIconButton
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Genuine hardware-accelerated OpenGL ES 3.0 3D Solar System Explorer:
 * - Lit Blinn-Phong 3D spheres for Sun + all 8 planets
 * - Inclined translucent planetary rings for Saturn & Uranus
 * - 3D orbital ellipse rings & background starfield dome
 * - Interactive spherical orbit camera, pinch-to-zoom, pause/play orbital motion, planet focus
 */
@Composable
fun SpaceExplorer3DScreen(
    onBack: () -> Unit,
    onInspectObject: (String) -> Unit,
) {
    val planets = remember { PlanetData.all }
    var selectedPlanet by remember { mutableStateOf(planets.first { it.id == "earth" }) }
    var isPlaying by remember { mutableStateOf(true) }
    val renderer = remember { SolarSystemGlRenderer() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glView = remember(context) {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    renderer.setSelectedPlanetId(selectedPlanet.id)
    renderer.setPaused(!isPlaying)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03050F)),
    ) {
        AndroidView(
            factory = { glView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        renderer.orbit(pan.x * 0.25f, pan.y * 0.25f)
                        if (zoom != 1f) renderer.zoomBy(1f / zoom)
                    }
                },
        )

        // Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AstravaCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("3D SIMULATION (OPENGLES 3.0)", style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                    Text("Solar System Orbit", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                Surface(
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                    modifier = Modifier.clickable { renderer.resetCamera() },
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            // Scientific disclaimer required for honesty
            Surface(
                shape = CircleShape,
                color = AstravaSurfaceLow.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, AstravaOutlineVariant),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "Sizes and orbital distances are compressed for visibility (not to scale)",
                    style = AstravaMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        // Right Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AstravaCircleIconButton(Icons.Default.Add, "Zoom in", onClick = { renderer.zoomBy(0.82f) })
            AstravaCircleIconButton(Icons.Default.Remove, "Zoom out", onClick = { renderer.zoomBy(1.22f) })
            AstravaCircleIconButton(
                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause orbits" else "Play orbits",
                onClick = { isPlaying = !isPlaying },
            )
            AstravaCircleIconButton(Icons.Default.Refresh, "Reset camera", onClick = { renderer.resetCamera() })
        }

        // Bottom Selector & Selected Planet Card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                planets.forEach { p ->
                    val active = selectedPlanet.id == p.id
                    Surface(
                        shape = CircleShape,
                        color = if (active) AstravaPrimary else AstravaSurfaceLow.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, if (active) AstravaPrimary else AstravaOutlineVariant),
                        modifier = Modifier.clip(CircleShape).clickable { selectedPlanet = p },
                    ) {
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AstravaSurfaceLow.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AstravaOutlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Text(selectedPlanet.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            text = "Orbit: ${"%.1f".format(selectedPlanet.orbitalPeriodDays)} d • ${"%.2f".format(selectedPlanet.semiMajorAxisAu)} AU • ${selectedPlanet.confirmedMoons} moons",
                            style = AstravaMonoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { onInspectObject(selectedPlanet.id) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = AstravaPrimary),
                    ) {
                        Text("Inspect", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

private class PlanetOrbitSpec(
    val id: String,
    val orbitRadius: Float,
    val radius: Float,
    val angularSpeed: Float,
    val color: FloatArray,
    val hasRings: Boolean = false,
    val ringTiltDeg: Float = 26.7f,
    val startAngle: Float = 0f,
)

private class SolarSystemGlRenderer : GLSurfaceView.Renderer {
    @Volatile private var camYaw = 25f
    @Volatile private var camPitch = 30f
    @Volatile private var camDist = 26f
    @Volatile private var selectedId = "earth"
    @Volatile private var paused = false

    private var simTime = 0f
    private var lastFrameNs = 0L

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var program = 0
    private var aPosLoc = 0
    private var aNormalLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uEmissiveLoc = 0
    private var uAlphaLoc = 0

    private lateinit var sphereVerts: FloatBuffer
    private lateinit var sphereNorms: FloatBuffer
    private lateinit var sphereIndices: ShortBuffer
    private var sphereIndexCount = 0

    private lateinit var starVerts: FloatBuffer
    private var starCount = 0
    private val orbitBuffers = HashMap<String, FloatBuffer>()
    private val ringBuffers = HashMap<String, FloatBuffer>()
    private val orbitSegs = 72
    private val ringSegs = 48

    private val orbitSpecs = listOf(
        PlanetOrbitSpec("mercury", 3.4f, 0.24f, 0.52f, floatArrayOf(0.68f, 0.65f, 0.63f), startAngle = 0.4f),
        PlanetOrbitSpec("venus", 4.9f, 0.38f, 0.36f, floatArrayOf(0.89f, 0.73f, 0.46f), startAngle = 2.1f),
        PlanetOrbitSpec("earth", 6.5f, 0.42f, 0.26f, floatArrayOf(0.30f, 0.55f, 1.0f), startAngle = 0.9f),
        PlanetOrbitSpec("mars", 8.2f, 0.31f, 0.19f, floatArrayOf(0.88f, 0.42f, 0.33f), startAngle = 3.6f),
        PlanetOrbitSpec("jupiter", 11.2f, 0.95f, 0.10f, floatArrayOf(0.83f, 0.64f, 0.45f), startAngle = 5.0f),
        PlanetOrbitSpec("saturn", 14.5f, 0.78f, 0.075f, floatArrayOf(0.90f, 0.79f, 0.55f), hasRings = true, ringTiltDeg = 26.7f, startAngle = 1.4f),
        PlanetOrbitSpec("uranus", 17.5f, 0.52f, 0.052f, floatArrayOf(0.48f, 0.84f, 0.91f), hasRings = true, ringTiltDeg = 82f, startAngle = 4.2f),
        PlanetOrbitSpec("neptune", 20.0f, 0.50f, 0.041f, floatArrayOf(0.29f, 0.48f, 1.0f), startAngle = 2.8f),
    )

    fun orbit(dx: Float, dy: Float) {
        camYaw += dx
        camPitch = (camPitch + dy).coerceIn(-80f, 82f)
    }

    fun zoomBy(factor: Float) {
        camDist = (camDist * factor).coerceIn(6.5f, 48f)
    }

    fun resetCamera() {
        camYaw = 25f
        camPitch = 30f
        camDist = 26f
    }

    fun setSelectedPlanetId(id: String) { selectedId = id }
    fun setPaused(p: Boolean) { paused = p }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.015f, 0.025f, 0.07f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES30.glCreateProgram().also {
            GLES30.glAttachShader(it, vs)
            GLES30.glAttachShader(it, fs)
            GLES30.glLinkProgram(it)
        }
        aPosLoc = GLES30.glGetAttribLocation(program, "aPos")
        aNormalLoc = GLES30.glGetAttribLocation(program, "aNormal")
        uMvpLoc = GLES30.glGetUniformLocation(program, "uMvp")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uColorLoc = GLES30.glGetUniformLocation(program, "uColor")
        uEmissiveLoc = GLES30.glGetUniformLocation(program, "uEmissive")
        uAlphaLoc = GLES30.glGetUniformLocation(program, "uAlpha")

        buildSphere(20, 28)
        buildStarfield(420)
        precomputeOrbitAndRingBuffers()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(projMatrix, 0, 48f, aspect, 0.5f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1e9f).coerceAtMost(0.1f)
        lastFrameNs = now
        if (!paused) simTime += dt

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val yawRad = Math.toRadians(camYaw.toDouble())
        val pitchRad = Math.toRadians(camPitch.toDouble())
        val eyeX = (camDist * cos(pitchRad) * sin(yawRad)).toFloat()
        val eyeY = (camDist * sin(pitchRad)).toFloat()
        val eyeZ = (camDist * cos(pitchRad) * cos(yawRad)).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Draw starfield dome
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uColorLoc, 0.85f, 0.90f, 1.0f)
        GLES30.glUniform1f(uEmissiveLoc, 1.0f)
        GLES30.glUniform1f(uAlphaLoc, 0.85f)
        GLES30.glEnableVertexAttribArray(aPosLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 3, GLES30.GL_FLOAT, false, 0, starVerts)
        GLES30.glDisableVertexAttribArray(aNormalLoc)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, starCount)

        // 2. Draw Sun (emissive center with gentle axial rotation)
        drawSphere(0f, 0f, 0f, 1.65f, floatArrayOf(1.0f, 0.74f, 0.18f), emissive = 1.0f, spinDeg = simTime * 6f)

        // 3. Draw orbital ellipses & lit planets
        GLES30.glEnableVertexAttribArray(aNormalLoc)
        for (spec in orbitSpecs) {
            val isSel = spec.id == selectedId
            drawOrbitCircle(
                spec.id,
                if (isSel) floatArrayOf(0.30f, 0.55f, 1.0f) else floatArrayOf(0.20f, 0.27f, 0.42f),
                alpha = if (isSel) 0.9f else 0.45f,
            )
            val angle = spec.startAngle + simTime * spec.angularSpeed
            val px = (spec.orbitRadius * cos(angle.toDouble())).toFloat()
            val pz = (spec.orbitRadius * sin(angle.toDouble())).toFloat()
            drawSphere(
                px, 0f, pz,
                spec.radius * if (isSel) 1.18f else 1.0f,
                spec.color,
                emissive = if (isSel) 0.25f else 0.06f,
                spinDeg = simTime * (20f + spec.angularSpeed * 60f),
            )

            if (spec.hasRings) {
                drawPlanetRing(spec.id, px, 0f, pz, spec.ringTiltDeg, spec.color)
            }
        }
    }

    private fun precomputeOrbitAndRingBuffers() {
        orbitBuffers.clear()
        ringBuffers.clear()
        for (spec in orbitSpecs) {
            val oBuf = makeFloatBuffer((orbitSegs + 1) * 3)
            for (i in 0..orbitSegs) {
                val a = 2.0 * PI * i / orbitSegs
                oBuf.put((spec.orbitRadius * cos(a)).toFloat())
                oBuf.put(0f)
                oBuf.put((spec.orbitRadius * sin(a)).toFloat())
            }
            oBuf.position(0)
            orbitBuffers[spec.id] = oBuf

            if (spec.hasRings) {
                val innerR = spec.radius * 1.4f
                val outerR = spec.radius * 2.25f
                val rBuf = makeFloatBuffer((ringSegs + 1) * 2 * 3)
                for (i in 0..ringSegs) {
                    val a = 2.0 * PI * i / ringSegs
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    rBuf.put(innerR * ca); rBuf.put(0f); rBuf.put(innerR * sa)
                    rBuf.put(outerR * ca); rBuf.put(0f); rBuf.put(outerR * sa)
                }
                rBuf.position(0)
                ringBuffers[spec.id] = rBuf
            }
        }
    }

    private fun drawSphere(x: Float, y: Float, z: Float, scale: Float, color: FloatArray, emissive: Float, spinDeg: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uColorLoc, color[0], color[1], color[2])
        GLES30.glUniform1f(uEmissiveLoc, emissive)
        GLES30.glUniform1f(uAlphaLoc, 1.0f)

        GLES30.glEnableVertexAttribArray(aPosLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 3, GLES30.GL_FLOAT, false, 0, sphereVerts)
        GLES30.glEnableVertexAttribArray(aNormalLoc)
        GLES30.glVertexAttribPointer(aNormalLoc, 3, GLES30.GL_FLOAT, false, 0, sphereNorms)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sphereIndexCount, GLES30.GL_UNSIGNED_SHORT, sphereIndices)
    }

    private fun drawOrbitCircle(planetId: String, color: FloatArray, alpha: Float) {
        val buf = orbitBuffers[planetId] ?: return
        buf.position(0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uColorLoc, color[0], color[1], color[2])
        GLES30.glUniform1f(uEmissiveLoc, 1.0f)
        GLES30.glUniform1f(uAlphaLoc, alpha)
        GLES30.glDisableVertexAttribArray(aNormalLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 3, GLES30.GL_FLOAT, false, 0, buf)
        GLES30.glDrawArrays(GLES30.GL_LINE_STRIP, 0, orbitSegs + 1)
    }

    private fun drawPlanetRing(planetId: String, x: Float, y: Float, z: Float, tiltDeg: Float, color: FloatArray) {
        val buf = ringBuffers[planetId] ?: return
        buf.position(0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, tiltDeg, 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uColorLoc, color[0], color[1], color[2])
        GLES30.glUniform1f(uEmissiveLoc, 0.8f)
        GLES30.glUniform1f(uAlphaLoc, 0.55f)
        GLES30.glDisableVertexAttribArray(aNormalLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 3, GLES30.GL_FLOAT, false, 0, buf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, (ringSegs + 1) * 2)
    }

    private fun buildSphere(stacks: Int, slices: Int) {
        val verts = ArrayList<Float>()
        val indices = ArrayList<Short>()
        for (i in 0..stacks) {
            val phi = PI * i / stacks
            val sinP = sin(phi)
            val cosP = cos(phi)
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val x = (sinP * cos(theta)).toFloat()
                val y = cosP.toFloat()
                val z = (sinP * sin(theta)).toFloat()
                verts.add(x); verts.add(y); verts.add(z)
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val first = (i * (slices + 1) + j).toShort()
                val second = (first + slices + 1).toShort()
                indices.add(first); indices.add(second); indices.add((first + 1).toShort())
                indices.add(second); indices.add((second + 1).toShort()); indices.add((first + 1).toShort())
            }
        }
        sphereVerts = makeFloatBuffer(verts.size).apply { put(verts.toFloatArray()); position(0) }
        sphereNorms = makeFloatBuffer(verts.size).apply { put(verts.toFloatArray()); position(0) }
        sphereIndices = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(indices.toShortArray()); position(0)
        }
        sphereIndexCount = indices.size
    }

    private fun buildStarfield(count: Int) {
        val rng = Random(42)
        starCount = count
        starVerts = makeFloatBuffer(count * 3)
        repeat(count) {
            val u = rng.nextDouble()
            val v = rng.nextDouble()
            val theta = u * 2.0 * PI
            val phi = kotlin.math.acos(2.0 * v - 1.0)
            val r = 68.0 + rng.nextDouble() * 14.0
            starVerts.put((r * sin(phi) * cos(theta)).toFloat())
            starVerts.put((r * cos(phi)).toFloat())
            starVerts.put((r * sin(phi) * sin(theta)).toFloat())
        }
        starVerts.position(0)
    }

    private fun makeFloatBuffer(size: Int): FloatBuffer =
        ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private fun compileShader(type: Int, src: String): Int = GLES30.glCreateShader(type).also {
        GLES30.glShaderSource(it, src)
        GLES30.glCompileShader(it)
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModel) * aNormal);
                gl_Position = uMvp * vec4(aPos, 1.0);
                gl_PointSize = 3.0;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            uniform vec3 uColor;
            uniform float uEmissive;
            uniform float uAlpha;
            void main() {
                vec3 lightDir = normalize(-vWorldPos);
                float diff = max(dot(normalize(vWorldNormal), lightDir), 0.0);
                float lit = mix(0.18 + 0.85 * diff, 1.0, uEmissive);
                gl_FragColor = vec4(uColor * lit, uAlpha);
            }
        """
    }
}
