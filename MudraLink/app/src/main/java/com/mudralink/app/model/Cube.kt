package com.mudralink.app.model

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.opengles.GL10

/**
 * A colored 3D cube for OpenGL ES 1.0 rendering.
 * Used to visualize IMU quaternion rotation from the Mudra band.
 */
class Cube {

    private val vertexBuffer: FloatBuffer
    private val colorBuffer: FloatBuffer
    private val drawListBuffer: ByteBuffer

    private val verticesPerFace = 6
    private val numFaces = 6

    // Cube vertex coordinates (6 faces, 2 triangles each = 36 vertices)
    private val cubeCoords = floatArrayOf(
        // Left face
        -1f, -1f, -1f, -1f, -1f, 1f, -1f, 1f, 1f,
        -1f, -1f, -1f, -1f, 1f, 1f, -1f, 1f, -1f,
        // Back face
        1f, -1f, -1f, -1f, 1f, -1f, -1f, -1f, -1f,
        1f, -1f, -1f, 1f, 1f, -1f, -1f, 1f, -1f,
        // Top face
        1f, 1f, -1f, 1f, 1f, 1f, -1f, 1f, -1f,
        1f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, -1f,
        // Right face
        1f, -1f, 1f, 1f, 1f, 1f, 1f, -1f, -1f,
        1f, 1f, 1f, 1f, 1f, -1f, 1f, -1f, -1f,
        // Front face
        1f, -1f, 1f, 1f, 1f, 1f, -1f, 1f, 1f,
        1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f,
        // Bottom face
        1f, -1f, -1f, 1f, -1f, 1f, -1f, -1f, -1f,
        1f, -1f, 1f, -1f, -1f, 1f, -1f, -1f, -1f
    )

    // Mudra brand colors - blue gradient per face
    private val faceColors = floatArrayOf(
        0.102f, 0.737f, 0.894f, 1.0f,  // Light cyan
        0.149f, 0.663f, 0.843f, 1.0f,  // Medium blue
        0.106f, 0.463f, 0.588f, 1.0f,  // Dark teal
        0.200f, 0.800f, 0.900f, 1.0f,  // Bright cyan
        0.149f, 0.663f, 0.843f, 1.0f,  // Medium blue
        0.070f, 0.350f, 0.500f, 1.0f   // Deep teal
    )

    private val drawOrder = ByteArray(36) { it.toByte() }

    init {
        // Vertex buffer
        vertexBuffer = ByteBuffer.allocateDirect(cubeCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(cubeCoords)
        vertexBuffer.position(0)

        // Color buffer - expand face colors to per-vertex
        val colors = FloatArray(verticesPerFace * numFaces * 4)
        for (face in 0 until numFaces) {
            for (v in 0 until verticesPerFace) {
                val idx = (face * verticesPerFace + v) * 4
                colors[idx] = faceColors[face * 4]
                colors[idx + 1] = faceColors[face * 4 + 1]
                colors[idx + 2] = faceColors[face * 4 + 2]
                colors[idx + 3] = faceColors[face * 4 + 3]
            }
        }
        colorBuffer = ByteBuffer.allocateDirect(colors.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(colors)
        colorBuffer.position(0)

        // Draw order buffer
        drawListBuffer = ByteBuffer.allocateDirect(drawOrder.size)
            .put(drawOrder)
        drawListBuffer.position(0)
    }

    fun draw(gl: GL10) {
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY)
        gl.glVertexPointer(3, GL10.GL_FLOAT, 0, vertexBuffer)

        gl.glEnableClientState(GL10.GL_COLOR_ARRAY)
        gl.glColorPointer(4, GL10.GL_FLOAT, 0, colorBuffer)

        gl.glDrawElements(GL10.GL_TRIANGLES, drawOrder.size, GL10.GL_UNSIGNED_BYTE, drawListBuffer)
    }
}
