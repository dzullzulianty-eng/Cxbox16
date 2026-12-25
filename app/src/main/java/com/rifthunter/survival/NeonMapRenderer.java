package com.rifthunter.survival;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.Random;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Lightweight native OpenGL ES 2.0 renderer for the NEON VERDANT map.
 * The scene contains procedural terrain, calm green grass, soft fog and
 * restrained floating spores. It deliberately contains no player or enemies.
 */
public final class NeonMapRenderer implements GLSurfaceView.Renderer {
    private static final int FLOATS_PER_VERTEX = 11;
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;
    private static final float MAP_SIZE = 84f;
    private static final int TERRAIN_CELLS = 92;
    private static final int GRASS_CLUMPS = 6500;
    private static final int ROCK_COUNT = 96;
    private static final int SHRUB_COUNT = 190;
    private static final int MOSS_PATCH_COUNT = 130;
    private static final int SPORE_COUNT = 48;

    private static final String TERRAIN_VERTEX =
            "attribute vec3 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec3 aColor;\n" +
            "attribute float aWind;\n" +
            "attribute float aGlow;\n" +
            "uniform mat4 uMvp;\n" +
            "uniform vec3 uCameraPos;\n" +
            "uniform float uTime;\n" +
            "varying vec3 vColor;\n" +
            "varying float vFog;\n" +
            "varying float vGlow;\n" +
            "varying vec3 vWorldPos;\n" +
            "void main(){\n" +
            " vec3 p=aPosition;\n" +
            " float breeze=sin(uTime*1.05+p.x*0.23+p.z*0.19)*0.045*aWind;\n" +
            " p.x+=breeze; p.z+=breeze*0.38;\n" +
            " vec3 n=normalize(aNormal);\n" +
            " vec3 lightDir=normalize(vec3(-0.38,0.86,0.34));\n" +
            " float diffuse=max(dot(n,lightDir),0.0);\n" +
            " float lighting=0.50+diffuse*0.44;\n" +
            " vColor=aColor*lighting;\n" +
            " vGlow=aGlow;\n" +
            " vWorldPos=p;\n" +
            " vFog=smoothstep(25.0,66.0,distance(p,uCameraPos));\n" +
            " gl_Position=uMvp*vec4(p,1.0);\n" +
            "}";

    private static final String TERRAIN_FRAGMENT =
            "precision mediump float;\n" +
            "varying vec3 vColor;\n" +
            "varying float vFog;\n" +
            "varying float vGlow;\n" +
            "varying vec3 vWorldPos;\n" +
            "void main(){\n" +
            " float grain=fract(sin(dot(floor(vWorldPos.xz*12.0),vec2(127.1,311.7)))*43758.5453);\n" +
            " float surfaceDetail=(grain-0.5)*0.018;\n" +
            " vec3 softEmission=vec3(0.018,0.052,0.012)*vGlow;\n" +
            " vec3 surfaceTint=vec3(surfaceDetail*0.62,surfaceDetail,surfaceDetail*0.70);\n" +
            " vec3 shaded=vColor+surfaceTint+softEmission;\n" +
            " vec3 fogColor=vec3(0.035,0.070,0.052);\n" +
            " gl_FragColor=vec4(mix(shaded,fogColor,vFog),1.0);\n" +
            "}";

    private static final String SPORE_VERTEX =
            "attribute vec3 aPosition;\n" +
            "uniform mat4 uMvp;\n" +
            "uniform float uTime;\n" +
            "void main(){\n" +
            " vec3 p=aPosition;\n" +
            " p.x+=sin(uTime*0.38+aPosition.z*0.31)*0.24;\n" +
            " p.y+=sin(uTime*0.62+aPosition.x*0.27)*0.16;\n" +
            " p.z+=cos(uTime*0.34+aPosition.x*0.22)*0.20;\n" +
            " gl_Position=uMvp*vec4(p,1.0);\n" +
            " gl_PointSize=clamp(8.0/gl_Position.w,2.0,6.0);\n" +
            "}";

    private static final String SPORE_FRAGMENT =
            "precision mediump float;\n" +
            "void main(){\n" +
            " vec2 p=gl_PointCoord-vec2(0.5);\n" +
            " float d=length(p)*2.0;\n" +
            " float a=(1.0-smoothstep(0.12,1.0,d))*0.26;\n" +
            " gl_FragColor=vec4(0.46,0.78,0.39,a);\n" +
            "}";

    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] mvp = new float[16];
    private final float[] eye = new float[3];

    private int terrainProgram;
    private int sporeProgram;
    private int groundVbo;
    private int groundIbo;
    private int grassVbo;
    private int sceneryVbo;
    private int sporeVbo;
    private int groundIndexCount;
    private int grassVertexCount;
    private int sceneryVertexCount;
    private float[] sceneryAvoidX;
    private float[] sceneryAvoidZ;
    private float[] sceneryAvoidRadius;
    private FloatBuffer sporeBuffer;

    private int aPosition;
    private int aNormal;
    private int aColor;
    private int aWind;
    private int aGlow;
    private int uMvp;
    private int uCameraPos;
    private int uTime;

    private int sporePosition;
    private int sporeMvp;
    private int sporeTime;

    private long startTimeNanos;
    private volatile float cameraYaw = 0.0f;
    private volatile float cameraPitch = 0.86f;
    private volatile float cameraDistance = 44f;
    private int surfaceWidth = 1;
    private int surfaceHeight = 1;

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.025f, 0.043f, 0.033f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        terrainProgram = createProgram(TERRAIN_VERTEX, TERRAIN_FRAGMENT);
        sporeProgram = createProgram(SPORE_VERTEX, SPORE_FRAGMENT);

        aPosition = GLES20.glGetAttribLocation(terrainProgram, "aPosition");
        aNormal = GLES20.glGetAttribLocation(terrainProgram, "aNormal");
        aColor = GLES20.glGetAttribLocation(terrainProgram, "aColor");
        aWind = GLES20.glGetAttribLocation(terrainProgram, "aWind");
        aGlow = GLES20.glGetAttribLocation(terrainProgram, "aGlow");
        uMvp = GLES20.glGetUniformLocation(terrainProgram, "uMvp");
        uCameraPos = GLES20.glGetUniformLocation(terrainProgram, "uCameraPos");
        uTime = GLES20.glGetUniformLocation(terrainProgram, "uTime");

        sporePosition = GLES20.glGetAttribLocation(sporeProgram, "aPosition");
        sporeMvp = GLES20.glGetUniformLocation(sporeProgram, "uMvp");
        sporeTime = GLES20.glGetUniformLocation(sporeProgram, "uTime");

        buildGround();
        buildScenery();
        buildGrass();
        buildSpores();
        startTimeNanos = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        surfaceWidth = Math.max(1, width);
        surfaceHeight = Math.max(1, height);
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight);
        float aspect = (float) surfaceWidth / (float) surfaceHeight;
        Matrix.perspectiveM(projection, 0, 49f, aspect, 0.1f, 150f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        float time = (System.nanoTime() - startTimeNanos) / 1_000_000_000f;
        updateCamera();

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        GLES20.glUseProgram(terrainProgram);
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
        GLES20.glUniform3f(uCameraPos, eye[0], eye[1], eye[2]);
        GLES20.glUniform1f(uTime, time);

        drawGround();
        drawScenery();
        drawGrass();
        drawSpores(time);
    }

    private void updateCamera() {
        float pitch = cameraPitch;
        float distance = cameraDistance;
        float yaw = cameraYaw;
        float horizontal = (float) (Math.cos(pitch) * distance);
        eye[0] = (float) (Math.sin(yaw) * horizontal);
        eye[1] = (float) (Math.sin(pitch) * distance);
        eye[2] = (float) (Math.cos(yaw) * horizontal);

        Matrix.setLookAtM(view, 0,
                eye[0], eye[1] + 0.4f, eye[2],
                0f, 0.05f, 0f,
                0f, 1f, 0f);
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0);
    }

    private void buildGround() {
        int side = TERRAIN_CELLS + 1;
        float[] vertices = new float[side * side * FLOATS_PER_VERTEX];
        int cursor = 0;
        float half = MAP_SIZE * 0.5f;
        float step = MAP_SIZE / TERRAIN_CELLS;

        for (int zIndex = 0; zIndex <= TERRAIN_CELLS; zIndex++) {
            for (int xIndex = 0; xIndex <= TERRAIN_CELLS; xIndex++) {
                float x = -half + xIndex * step;
                float z = -half + zIndex * step;
                float y = terrainHeight(x, z);
                float left = terrainHeight(x - 0.12f, z);
                float right = terrainHeight(x + 0.12f, z);
                float back = terrainHeight(x, z - 0.12f);
                float front = terrainHeight(x, z + 0.12f);
                float nx = left - right;
                float nz = back - front;
                float ny = 0.24f;
                float length = length3(nx, ny, nz);
                nx /= length;
                ny /= length;
                nz /= length;

                float variation = noise(x * 0.7f, z * 0.7f);
                float green = 0.145f + variation * 0.025f;
                float red = 0.070f + variation * 0.012f;
                float blue = 0.082f + variation * 0.014f;

                cursor = putVertex(vertices, cursor, x, y, z,
                        nx, ny, nz, red, green, blue, 0f, 0f);
            }
        }

        short[] indices = new short[TERRAIN_CELLS * TERRAIN_CELLS * 6];
        int index = 0;
        for (int z = 0; z < TERRAIN_CELLS; z++) {
            for (int x = 0; x < TERRAIN_CELLS; x++) {
                int a = z * side + x;
                int b = a + 1;
                int d = a + side;
                int c = d + 1;
                indices[index++] = (short) a;
                indices[index++] = (short) d;
                indices[index++] = (short) b;
                indices[index++] = (short) b;
                indices[index++] = (short) d;
                indices[index++] = (short) c;
            }
        }

        groundIndexCount = indices.length;
        groundVbo = uploadFloatBuffer(vertices, GLES20.GL_STATIC_DRAW);
        groundIbo = uploadShortBuffer(indices, GLES20.GL_STATIC_DRAW);
    }

    private void buildGrass() {
        float[] vertices = new float[GRASS_CLUMPS * 2 * 6 * FLOATS_PER_VERTEX];
        int cursor = 0;
        Random random = new Random(0x4E454F4E56455244L);
        float half = MAP_SIZE * 0.5f - 0.7f;

        for (int i = 0; i < GRASS_CLUMPS; i++) {
            float x = 0f;
            float z = 0f;
            int attempts = 0;
            do {
                x = (random.nextFloat() * 2f - 1f) * half;
                z = (random.nextFloat() * 2f - 1f) * half;
                attempts++;
            } while (attempts < 9 && isNearScenery(x, z));
            float baseY = terrainHeight(x, z) + 0.012f;
            float baseHeight = 0.18f + random.nextFloat() * 0.27f;
            float width = 0.025f + random.nextFloat() * 0.025f;
            float tone = random.nextFloat();

            for (int crossed = 0; crossed < 2; crossed++) {
                float angle = random.nextFloat() * 6.2831853f + crossed * 1.5707963f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float lean = 0.025f + random.nextFloat() * 0.075f;
                float topX = x + dirX * lean;
                float topZ = z + dirZ * lean;
                float topWidth = width * 0.10f;
                float nx = dirX;
                float nz = dirZ;

                float baseR = 0.095f + tone * 0.035f;
                float baseG = 0.27f + tone * 0.10f;
                float baseB = 0.070f + tone * 0.025f;
                float tipR = 0.16f + tone * 0.045f;
                float tipG = 0.47f + tone * 0.13f;
                float tipB = 0.085f + tone * 0.035f;

                float lx = x - sideX * width;
                float lz = z - sideZ * width;
                float rx = x + sideX * width;
                float rz = z + sideZ * width;
                float tlx = topX - sideX * topWidth;
                float tlz = topZ - sideZ * topWidth;
                float trx = topX + sideX * topWidth;
                float trz = topZ + sideZ * topWidth;
                float topY = baseY + baseHeight;

                cursor = putVertex(vertices, cursor, lx, baseY, lz, nx, 0.2f, nz, baseR, baseG, baseB, 0f, 0.12f);
                cursor = putVertex(vertices, cursor, rx, baseY, rz, nx, 0.2f, nz, baseR, baseG, baseB, 0f, 0.12f);
                cursor = putVertex(vertices, cursor, tlx, topY, tlz, nx, 0.2f, nz, tipR, tipG, tipB, 1f, 0.82f);
                cursor = putVertex(vertices, cursor, tlx, topY, tlz, nx, 0.2f, nz, tipR, tipG, tipB, 1f, 0.82f);
                cursor = putVertex(vertices, cursor, rx, baseY, rz, nx, 0.2f, nz, baseR, baseG, baseB, 0f, 0.12f);
                cursor = putVertex(vertices, cursor, trx, topY, trz, nx, 0.2f, nz, tipR, tipG, tipB, 1f, 0.82f);
            }
        }

        grassVertexCount = cursor / FLOATS_PER_VERTEX;
        grassVbo = uploadFloatBuffer(vertices, GLES20.GL_STATIC_DRAW);
    }

    /**
     * Builds every natural detail into one buffer to keep draw calls low:
     * irregular low-poly stones, broad-leaf shrubs, and soft moss patches.
     */
    private void buildScenery() {
        int vertexCapacity =
                ROCK_COUNT * 8 * 9
                        + SHRUB_COUNT * 5 * 6
                        + MOSS_PATCH_COUNT * 6 * 3;
        float[] vertices = new float[vertexCapacity * FLOATS_PER_VERTEX];
        int cursor = 0;
        Random random = new Random(0x4E41545552414C31L);
        float half = MAP_SIZE * 0.5f - 1.0f;
        sceneryAvoidX = new float[ROCK_COUNT + SHRUB_COUNT];
        sceneryAvoidZ = new float[ROCK_COUNT + SHRUB_COUNT];
        sceneryAvoidRadius = new float[ROCK_COUNT + SHRUB_COUNT];

        // Low-contrast moss stains soften the terrain and break up flat color.
        for (int patch = 0; patch < MOSS_PATCH_COUNT; patch++) {
            float x = (random.nextFloat() * 2f - 1f) * half;
            float z = (random.nextFloat() * 2f - 1f) * half;
            float radiusX = 0.28f + random.nextFloat() * 0.72f;
            float radiusZ = radiusX * (0.48f + random.nextFloat() * 0.52f);
            float rotation = random.nextFloat() * 6.2831853f;
            float tint = random.nextFloat();
            float red = 0.030f + tint * 0.018f;
            float green = 0.088f + tint * 0.040f;
            float blue = 0.035f + tint * 0.018f;
            float centerY = terrainHeight(x, z) + 0.008f;

            for (int side = 0; side < 6; side++) {
                float a0 = rotation + side * (6.2831853f / 6f);
                float a1 = rotation + (side + 1) * (6.2831853f / 6f);
                float x0 = x + (float) Math.cos(a0) * radiusX;
                float z0 = z + (float) Math.sin(a0) * radiusZ;
                float x1 = x + (float) Math.cos(a1) * radiusX;
                float z1 = z + (float) Math.sin(a1) * radiusZ;
                float y0 = terrainHeight(x0, z0) + 0.008f;
                float y1 = terrainHeight(x1, z1) + 0.008f;
                float shade = 0.88f + random.nextFloat() * 0.18f;

                cursor = appendTriangle(vertices, cursor,
                        x, centerY, z,
                        x0, y0, z0,
                        x1, y1, z1,
                        0.08f, 0.96f, -0.04f,
                        red * shade, green * shade, blue * shade,
                        0f, 0.02f);
            }
        }

        // Rounded, chipped rocks. The ring silhouette varies per stone.
        for (int rock = 0; rock < ROCK_COUNT; rock++) {
            float x = (random.nextFloat() * 2f - 1f) * half;
            float z = (random.nextFloat() * 2f - 1f) * half;
            float radius = 0.22f + random.nextFloat() * 0.54f;
            sceneryAvoidX[rock] = x;
            sceneryAvoidZ[rock] = z;
            sceneryAvoidRadius[rock] = radius * 1.28f;
            float height = 0.20f + random.nextFloat() * 0.43f;
            float baseY = terrainHeight(x, z) + 0.012f;
            float rotation = random.nextFloat() * 6.2831853f;
            float[] lowerX = new float[8];
            float[] lowerY = new float[8];
            float[] lowerZ = new float[8];
            float[] upperX = new float[8];
            float[] upperY = new float[8];
            float[] upperZ = new float[8];

            for (int side = 0; side < 8; side++) {
                float angle = rotation + side * (6.2831853f / 8f);
                float irregular = 0.78f + random.nextFloat() * 0.34f;
                float upperIrregular = 0.78f + random.nextFloat() * 0.32f;
                lowerX[side] = x + (float) Math.cos(angle) * radius * irregular;
                lowerZ[side] = z + (float) Math.sin(angle) * radius * irregular;
                lowerY[side] = terrainHeight(lowerX[side], lowerZ[side]) + 0.014f;
                upperX[side] = x + (float) Math.cos(angle + 0.06f) * radius * 0.67f * upperIrregular;
                upperZ[side] = z + (float) Math.sin(angle + 0.06f) * radius * 0.67f * upperIrregular;
                upperY[side] = baseY + height * (0.68f + random.nextFloat() * 0.08f);
            }

            float topX = x + (random.nextFloat() - 0.5f) * radius * 0.18f;
            float topZ = z + (random.nextFloat() - 0.5f) * radius * 0.18f;
            float topY = baseY + height;
            float rockTone = random.nextFloat();
            float baseR = 0.105f + rockTone * 0.045f;
            float baseG = 0.145f + rockTone * 0.060f;
            float baseB = 0.135f + rockTone * 0.045f;

            for (int side = 0; side < 8; side++) {
                int next = (side + 1) & 7;
                float nx = (lowerX[side] + lowerX[next] + upperX[side] - x * 3f) / 3f;
                float nz = (lowerZ[side] + lowerZ[next] + upperZ[side] - z * 3f) / 3f;
                float normalLength = length3(nx, 0.38f, nz);
                nx /= normalLength;
                float ny = 0.38f / normalLength;
                nz /= normalLength;
                float shade = 0.78f + random.nextFloat() * 0.30f;

                cursor = appendTriangle(vertices, cursor,
                        lowerX[side], lowerY[side], lowerZ[side],
                        lowerX[next], lowerY[next], lowerZ[next],
                        upperX[side], upperY[side], upperZ[side],
                        nx, ny, nz,
                        baseR * shade, baseG * shade, baseB * shade,
                        0f, 0.015f);
                cursor = appendTriangle(vertices, cursor,
                        lowerX[next], lowerY[next], lowerZ[next],
                        upperX[next], upperY[next], upperZ[next],
                        upperX[side], upperY[side], upperZ[side],
                        nx, ny, nz,
                        baseR * shade * 0.94f, baseG * shade * 0.96f,
                        baseB * shade * 1.04f,
                        0f, 0.015f);

                float capTint = 0.90f + random.nextFloat() * 0.22f;
                cursor = appendTriangle(vertices, cursor,
                        upperX[side], upperY[side], upperZ[side],
                        upperX[next], upperY[next], upperZ[next],
                        topX, topY, topZ,
                        0.04f, 0.98f, 0.12f,
                        (baseR * 0.76f + 0.025f) * capTint,
                        (baseG * 0.82f + 0.035f) * capTint,
                        (baseB * 0.78f + 0.018f) * capTint,
                        0f, 0.025f);
            }
        }

        // Five-leaf ground shrubs provide scale and softer organic silhouettes.
        for (int shrub = 0; shrub < SHRUB_COUNT; shrub++) {
            float x = (random.nextFloat() * 2f - 1f) * half;
            float z = (random.nextFloat() * 2f - 1f) * half;
            float plantScale = 0.72f + random.nextFloat() * 0.70f;
            int avoidIndex = ROCK_COUNT + shrub;
            sceneryAvoidX[avoidIndex] = x;
            sceneryAvoidZ[avoidIndex] = z;
            sceneryAvoidRadius[avoidIndex] = 0.20f * plantScale;
            float baseY = terrainHeight(x, z) + 0.018f;
            float tone = random.nextFloat();

            for (int leaf = 0; leaf < 5; leaf++) {
                float angle = random.nextFloat() * 6.2831853f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float height = (0.18f + random.nextFloat() * 0.23f) * plantScale;
                float width = (0.055f + random.nextFloat() * 0.060f) * plantScale;
                float lean = height * (0.22f + random.nextFloat() * 0.24f);
                float tipX = x + dirX * lean;
                float tipZ = z + dirZ * lean;
                float midX = x + dirX * lean * 0.48f;
                float midZ = z + dirZ * lean * 0.48f;
                float middleY = baseY + height * 0.56f;
                float tipY = baseY + height;
                float leftX = midX - sideX * width;
                float leftZ = midZ - sideZ * width;
                float rightX = midX + sideX * width;
                float rightZ = midZ + sideZ * width;

                float leafRed = 0.065f + tone * 0.030f;
                float leafGreen = 0.205f + tone * 0.085f;
                float leafBlue = 0.050f + tone * 0.025f;
                float tipRed = leafRed * 1.22f;
                float tipGreen = leafGreen * 1.28f;
                float tipBlue = leafBlue * 1.18f;
                float leafNx = dirX * 0.32f;
                float leafNz = dirZ * 0.32f;

                cursor = appendTriangle(vertices, cursor,
                        x, baseY, z, leftX, middleY, leftZ,
                        tipX, tipY, tipZ,
                        leafNx, 0.90f, leafNz,
                        leafRed, leafGreen, leafBlue, 0.12f, 0.10f);
                cursor = appendTriangle(vertices, cursor,
                        x, baseY, z, tipX, tipY, tipZ,
                        rightX, middleY, rightZ,
                        leafNx, 0.90f, leafNz,
                        tipRed, tipGreen, tipBlue, 0.72f, 0.28f);
            }
        }

        sceneryVertexCount = cursor / FLOATS_PER_VERTEX;
        sceneryVbo = uploadFloatBuffer(vertices, GLES20.GL_STATIC_DRAW);
    }

    private boolean isNearScenery(float x, float z) {
        if (sceneryAvoidX == null) return false;
        for (int i = 0; i < sceneryAvoidX.length; i++) {
            float dx = x - sceneryAvoidX[i];
            float dz = z - sceneryAvoidZ[i];
            float radius = sceneryAvoidRadius[i];
            if (dx * dx + dz * dz < radius * radius) return true;
        }
        return false;
    }

    private int appendTriangle(float[] target, int offset,
                               float ax, float ay, float az,
                               float bx, float by, float bz,
                               float cx, float cy, float cz,
                               float nx, float ny, float nz,
                               float red, float green, float blue,
                               float wind, float glow) {
        float normalLength = length3(nx, ny, nz);
        if (normalLength < 0.0001f) normalLength = 1f;
        nx /= normalLength;
        ny /= normalLength;
        nz /= normalLength;

        offset = putVertex(target, offset, ax, ay, az, nx, ny, nz,
                red, green, blue, wind, glow);
        offset = putVertex(target, offset, bx, by, bz, nx, ny, nz,
                red, green, blue, wind, glow);
        offset = putVertex(target, offset, cx, cy, cz, nx, ny, nz,
                red, green, blue, wind, glow);
        return offset;
    }

    private void buildSpores() {
        float[] points = new float[SPORE_COUNT * 3];
        Random random = new Random(0x53504F524553L);
        float half = MAP_SIZE * 0.42f;
        for (int i = 0; i < SPORE_COUNT; i++) {
            points[i * 3] = (random.nextFloat() * 2f - 1f) * half;
            points[i * 3 + 1] = 0.45f + random.nextFloat() * 2.4f;
            points[i * 3 + 2] = (random.nextFloat() * 2f - 1f) * half;
        }
        sporeBuffer = makeFloatBuffer(points);
        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        sporeVbo = ids[0];
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, sporeVbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, points.length * 4,
                sporeBuffer, GLES20.GL_STATIC_DRAW);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
    }

    private void drawGround() {
        bindTerrainAttributes(groundVbo);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, groundIbo);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, groundIndexCount,
                GLES20.GL_UNSIGNED_SHORT, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
        disableTerrainAttributes();
    }

    private void drawScenery() {
        bindTerrainAttributes(sceneryVbo);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, sceneryVertexCount);
        disableTerrainAttributes();
    }

    private void drawGrass() {
        bindTerrainAttributes(grassVbo);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, grassVertexCount);
        disableTerrainAttributes();
    }

    private void drawSpores(float time) {
        GLES20.glUseProgram(sporeProgram);
        GLES20.glUniformMatrix4fv(sporeMvp, 1, false, mvp, 0);
        GLES20.glUniform1f(sporeTime, time);

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, sporeVbo);
        GLES20.glEnableVertexAttribArray(sporePosition);
        GLES20.glVertexAttribPointer(sporePosition, 3, GLES20.GL_FLOAT,
                false, 3 * 4, 0);

        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glDepthMask(false);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE);
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, SPORE_COUNT);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(true);
        GLES20.glDisableVertexAttribArray(sporePosition);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
    }

    private void bindTerrainAttributes(int buffer) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer);
        GLES20.glEnableVertexAttribArray(aPosition);
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT,
                false, STRIDE_BYTES, 0);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT,
                false, STRIDE_BYTES, 3 * 4);
        GLES20.glEnableVertexAttribArray(aColor);
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT,
                false, STRIDE_BYTES, 6 * 4);
        GLES20.glEnableVertexAttribArray(aWind);
        GLES20.glVertexAttribPointer(aWind, 1, GLES20.GL_FLOAT,
                false, STRIDE_BYTES, 9 * 4);
        GLES20.glEnableVertexAttribArray(aGlow);
        GLES20.glVertexAttribPointer(aGlow, 1, GLES20.GL_FLOAT,
                false, STRIDE_BYTES, 10 * 4);
    }

    private void disableTerrainAttributes() {
        GLES20.glDisableVertexAttribArray(aPosition);
        GLES20.glDisableVertexAttribArray(aNormal);
        GLES20.glDisableVertexAttribArray(aColor);
        GLES20.glDisableVertexAttribArray(aWind);
        GLES20.glDisableVertexAttribArray(aGlow);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
    }

    private int uploadFloatBuffer(float[] data, int usage) {
        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]);
        FloatBuffer buffer = makeFloatBuffer(data);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.length * 4, buffer, usage);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        return ids[0];
    }

    private int uploadShortBuffer(short[] data, int usage) {
        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[0]);
        ShortBuffer buffer = ByteBuffer.allocateDirect(data.length * 2)
                .order(ByteOrder.nativeOrder()).asShortBuffer();
        buffer.put(data).position(0);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, data.length * 2,
                buffer, usage);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
        return ids[0];
    }

    private static FloatBuffer makeFloatBuffer(float[] data) {
        FloatBuffer buffer = ByteBuffer.allocateDirect(data.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        buffer.put(data).position(0);
        return buffer;
    }

    private static int putVertex(float[] target, int offset,
                                 float x, float y, float z,
                                 float nx, float ny, float nz,
                                 float red, float green, float blue,
                                 float wind, float glow) {
        target[offset++] = x;
        target[offset++] = y;
        target[offset++] = z;
        target[offset++] = nx;
        target[offset++] = ny;
        target[offset++] = nz;
        target[offset++] = red;
        target[offset++] = green;
        target[offset++] = blue;
        target[offset++] = wind;
        target[offset++] = glow;
        return offset;
    }

    private static float terrainHeight(float x, float z) {
        return (float) (0.17 * Math.sin(x * 0.105) * Math.cos(z * 0.11)
                + 0.09 * Math.sin((x + z) * 0.19)
                + 0.045 * Math.cos((x - z) * 0.27));
    }

    private static float noise(float x, float z) {
        return (float) (0.5 + 0.5 * Math.sin(x * 1.71 + Math.sin(z * 1.13)));
    }

    private static float length3(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private static int createProgram(String vertexSource, String fragmentSource) {
        int vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
        int fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        int program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vertex);
        GLES20.glAttachShader(program, fragment);
        GLES20.glLinkProgram(program);
        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(program);
            GLES20.glDeleteProgram(program);
            throw new IllegalStateException("Shader link failed: " + log);
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);
        return program;
    }

    private static int compileShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new IllegalStateException("Shader compile failed: " + log);
        }
        return shader;
    }

    public void orbit(float deltaX, float deltaY) {
        cameraYaw += deltaX * 0.006f;
        cameraPitch = clamp(cameraPitch + deltaY * 0.004f, 0.42f, 1.18f);
    }

    public void zoom(float scaleDelta) {
        cameraDistance = clamp(cameraDistance / scaleDelta, 23f, 72f);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
