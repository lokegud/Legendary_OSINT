package com.mudralink.app.model

import android.opengl.GLSurfaceView
import android.opengl.GLU
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.acos
import kotlin.math.sin

/**
 * OpenGL ES 1.0 renderer that displays a 3D cube controlled by
 * quaternion data from the Mudra IMU sensor.
 */
class CubeRenderer : GLSurfaceView.Renderer {

    private var rotQuat = floatArrayOf(1.0f, 0.0f, 0.0f, 0.0f)
    private val cube = Cube()

    fun setRotationQuaternion(quat: FloatArray) {
        rotQuat = quat
    }

    override fun onSurfaceCreated(gl: GL10, config: EGLConfig) {
        gl.glEnable(GL10.GL_DEPTH_TEST)
        gl.glClearColor(0.95f, 0.95f, 0.95f, 1.0f)
    }

    override fun onSurfaceChanged(gl: GL10, width: Int, height: Int) {
        gl.glViewport(0, 0, width, height)
        gl.glMatrixMode(GL10.GL_PROJECTION)
        gl.glLoadIdentity()
        GLU.gluPerspective(gl, 50.0f, width.toFloat() / height, 0.1f, 100.0f)
        gl.glMatrixMode(GL10.GL_MODELVIEW)
        gl.glLoadIdentity()
    }

    override fun onDrawFrame(gl: GL10) {
        gl.glClear(GL10.GL_COLOR_BUFFER_BIT or GL10.GL_DEPTH_BUFFER_BIT)
        gl.glLoadIdentity()
        gl.glTranslatef(0.0f, 0.0f, -6.0f)

        val aa = quaternionToAxisAngle(rotQuat)
        gl.glRotatef(aa[0], aa[1], aa[2], aa[3])

        cube.draw(gl)
    }

    private fun quaternionToAxisAngle(q: FloatArray): FloatArray {
        val w = q[0].coerceIn(-1.0f, 1.0f)
        val angleRad = acos(w) * 2.0f
        val sinHalf = sin(angleRad / 2.0f)

        return if (sinHalf > 0.0001f) {
            floatArrayOf(
                Math.toDegrees(angleRad.toDouble()).toFloat(),
                q[1] / sinHalf,
                q[2] / sinHalf,
                q[3] / sinHalf
            )
        } else {
            floatArrayOf(0f, 1f, 0f, 0f)
        }
    }
}
