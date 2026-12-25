package com.rifthunter.survival;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.Random;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Lightweight native OpenGL ES 2.0 renderer for the NEON VERDANT map.
 * The scene contains procedural terrain, grounded vegetation, contact shadows,
 * a shaded creek, soft fog and restrained particles. It deliberately contains no player or enemies.
 */
public final class NeonMapRenderer implements GLSurfaceView.Renderer {
    public interface FailureListener {
        void onRendererFailure(String message);
    }

    private static final String LOG_TAG = "RiftHunterRenderer";
    private static final int FLOATS_PER_VERTEX = 11;
    private static final int STRIDE_BYTES = FLOATS_PER_VERTEX * 4;
    private static final float MAP_SIZE = 84f;
    private static final int TERRAIN_CELLS = 92;
    private static final int GRASS_CLUMPS = 4800;
    private static final int ROCK_COUNT = 96;
    private static final int SHRUB_COUNT = 190;
    private static final int MOSS_PATCH_COUNT = 130;
    private static final int TREE_COUNT = 32;
    private static final int FERN_COUNT = 72;
    private static final int FLOWER_COUNT = 160;
    private static final int STREAM_SEGMENTS = 108;
    private static final int STREAM_WATER_VERTICES_PER_SEGMENT = 12;
    private static final int STREAM_BANK_VERTICES_PER_SEGMENT = 12;
    private static final int STREAM_RIPPLE_COUNT = 32;
    private static final int FALLEN_LOG_COUNT = 26;
    private static final int LEAF_LITTER_COUNT = 420;
    private static final int TWIG_COUNT = 110;
    private static final int CREEK_PEBBLE_COUNT = 176;
    private static final int CREEK_PEBBLE_VERTICES_PER_OBJECT = 18;
    private static final int ROCK_MOSS_VERTICES_PER_ROCK = 3;
    private static final int LOG_VERTICES_PER_OBJECT = 96;
    private static final int LEAF_VERTICES_PER_OBJECT = 9;
    private static final int TWIG_VERTICES_PER_OBJECT = 6;
    private static final int TREE_ROOT_VERTICES_PER_TREE = 36;
    private static final int TREE_SHADOW_WEDGES = 12;
    private static final int ROCK_SHADOW_WEDGES = 8;
    private static final int LOG_SHADOW_WEDGES = 12;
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
            "varying float vWater;\n" +
            "varying float vGround;\n" +
            "varying vec3 vWorldPos;\n" +
            "void main(){\n" +
            " vec3 p=aPosition;\n" +
            " float broadGust=sin(uTime*0.78+p.x*0.11+p.z*0.13)*0.030;\n" +
            " float leafFlutter=sin(uTime*1.34+p.z*0.47+p.x*0.29)*0.010;\n" +
            " float breeze=(broadGust+leafFlutter)*max(aWind,0.0);\n" +
            " p.x+=breeze; p.z+=breeze*0.42;\n" +
            " float groundMask=step(1.5,-aWind);\n" +
            " float flowMask=step(0.5,-aWind)*(1.0-groundMask);\n" +
            " p.y+=sin(uTime*1.55+p.x*1.35+p.z*1.9)*0.010*flowMask;\n" +
            " vec3 n=normalize(aNormal);\n" +
            " vec3 lightDir=normalize(vec3(-0.38,0.86,0.34));\n" +
            " float diffuse=max(dot(n,lightDir),0.0);\n" +
            " float hemi=0.40+max(n.y,0.0)*0.10;\n" +
            " float direct=diffuse*0.42;\n" +
            " float lighting=hemi+direct;\n" +
            " vColor=aColor*lighting;\n" +
            " vGlow=aGlow;\n" +
            " vWater=flowMask;\n" +
            " vGround=groundMask;\n" +
            " vWorldPos=p;\n" +
            " vFog=smoothstep(25.0,66.0,distance(p,uCameraPos));\n" +
            " gl_Position=uMvp*vec4(p,1.0);\n" +
            "}";

    private static final String TERRAIN_FRAGMENT =
            "precision mediump float;\n" +
            "uniform float uTime;\n" +
            "varying vec3 vColor;\n" +
            "varying float vFog;\n" +
            "varying float vGlow;\n" +
            "varying float vWater;\n" +
            "varying float vGround;\n" +
            "varying vec3 vWorldPos;\n" +
            "void main(){\n" +
            " float grain=fract(sin(dot(floor(vWorldPos.xz*12.0),vec2(127.1,311.7)))*43758.5453);\n" +
            " float surfaceDetail=(grain-0.5)*0.018;\n" +
            " vec3 softEmission=vec3(0.010,0.026,0.008)*vGlow;\n" +
            " vec3 surfaceTint=vec3(surfaceDetail*0.62,surfaceDetail,surfaceDetail*0.70);\n" +
            " vec3 shaded=vColor+surfaceTint+softEmission;\n" +
            " float groundMask=smoothstep(0.5,0.8,vGround);\n" +
            " float soilHash=fract(sin(dot(floor(vWorldPos.xz*27.0),vec2(37.719,91.173)))*43758.5453);\n" +
            " float soilGrain=(soilHash-0.5)*0.014;\n" +
            " float soilPatch=sin(vWorldPos.x*0.72+sin(vWorldPos.z*0.83))*sin(vWorldPos.z*0.58-vWorldPos.x*0.34)*0.004;\n" +
            " float soilFleck=step(0.992,soilHash)*0.018;\n" +
            " vec3 soilDetail=vec3(soilGrain*0.62+soilPatch+soilFleck*0.42,soilGrain+soilPatch+soilFleck*0.32,soilGrain*0.72+soilPatch*0.8+soilFleck*0.20);\n" +
            " shaded+=soilDetail*groundMask;\n" +
            " float barkMask=smoothstep(0.0012,0.0018,vGlow)*(1.0-smoothstep(0.0030,0.0040,vGlow));\n" +
            " float barkGrain=sin(vWorldPos.y*19.0+sin(vWorldPos.x*11.0+vWorldPos.z*8.0)*1.8);\n" +
            " float barkGroove=1.0-smoothstep(0.12,0.42,abs(barkGrain));\n" +
            " shaded*=1.0-barkGroove*barkMask*0.105;\n" +
            " float waterMask=smoothstep(0.5,0.8,vWater);\n" +
            " float waveA=sin(vWorldPos.x*2.4+vWorldPos.z*0.92+uTime*1.05);\n" +
            " float waveB=sin(vWorldPos.z*3.7-vWorldPos.x*1.18-uTime*0.78);\n" +
            " float fineRipple=0.5+0.5*sin(vWorldPos.x*5.1+vWorldPos.z*2.2+uTime*1.7);\n" +
            " float glint=pow(max(0.0,waveA*waveB),5.0);\n" +
            " float reflectedLight=glint*0.55+pow(fineRipple,10.0)*0.12;\n" +
            " vec3 waterBase=vColor*vec3(0.70,0.95,1.03);\n" +
            " vec3 waterDetail=vec3(0.010,0.030,0.035)*fineRipple+vec3(0.050,0.090,0.082)*reflectedLight;\n" +
            " shaded=mix(shaded,waterBase+waterDetail,waterMask);\n" +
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
    private volatile boolean rendererReady;
    private volatile FailureListener failureListener;
    private volatile float cameraYaw = 0.0f;
    private volatile float cameraPitch = 0.86f;
    private volatile float cameraDistance = 44f;
    private int surfaceWidth = 1;
    private int surfaceHeight = 1;

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        rendererReady = false;
        try {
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

            validateRequiredLocations();

            buildGround();
            buildScenery();
            buildGrass();
            buildSpores();
            startTimeNanos = System.nanoTime();
            rendererReady = true;
            Log.i(LOG_TAG, "OpenGL ES 2.0 renderer initialized. Grass clumps=" + GRASS_CLUMPS
                    + ", scenery vertices=" + sceneryVertexCount
                    + ", grass vertices=" + grassVertexCount + ".");
        } catch (RuntimeException error) {
            reportInitializationFailure("OpenGL initialization failed", error);
        } catch (OutOfMemoryError error) {
            reportInitializationFailure("Not enough memory to initialize the scene", error);
        }
    }

    public void setFailureListener(FailureListener listener) {
        failureListener = listener;
    }

    private void reportInitializationFailure(String stage, Throwable error) {
        rendererReady = false;
        String detail = error.getMessage();
        String message = stage + (detail == null || detail.trim().isEmpty()
                ? "" : ": " + detail);
        Log.e(LOG_TAG, message, error);
        FailureListener listener = failureListener;
        if (listener != null) {
            listener.onRendererFailure(message);
        }
    }

    private void validateRequiredLocations() {
        if (aPosition < 0 || aNormal < 0 || aColor < 0 || aWind < 0 || aGlow < 0) {
            throw new IllegalStateException("A required terrain shader attribute is unavailable.");
        }
        if (sporePosition < 0) {
            throw new IllegalStateException("The spore shader attribute is unavailable.");
        }
        if (uMvp < 0 || uCameraPos < 0 || uTime < 0
                || sporeMvp < 0 || sporeTime < 0) {
            throw new IllegalStateException("A required shader uniform is unavailable.");
        }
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
        if (!rendererReady) {
            GLES20.glClearColor(0.030f, 0.022f, 0.030f, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            return;
        }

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
                        nx, ny, nz, red, green, blue, -2f, 0f);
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
        // Three bent, tapered blades per clump create a fuller but still cheap silhouette.
        float[] vertices = new float[GRASS_CLUMPS * 3 * 12 * FLOATS_PER_VERTEX];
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
            float clumpHeight = 0.21f + random.nextFloat() * 0.24f;
            float tone = random.nextFloat();
            float baseR = 0.070f + tone * 0.034f;
            float baseG = 0.205f + tone * 0.085f;
            float baseB = 0.046f + tone * 0.030f;
            float midR = baseR * 1.10f;
            float midG = baseG * 1.14f;
            float midB = baseB * 1.08f;
            float tipR = 0.105f + tone * 0.045f;
            float tipG = 0.335f + tone * 0.095f;
            float tipB = 0.060f + tone * 0.035f;

            float baseAngle = random.nextFloat() * 6.2831853f;
            for (int blade = 0; blade < 3; blade++) {
                float angle = baseAngle + blade * 2.0943951f
                        + (random.nextFloat() - 0.5f) * 0.36f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float bladeHeight = clumpHeight * (0.78f + random.nextFloat() * 0.34f);
                float width = 0.020f + random.nextFloat() * 0.020f;
                float lean = 0.055f + random.nextFloat() * 0.12f;

                float midX = x + dirX * lean * 0.43f;
                float midZ = z + dirZ * lean * 0.43f;
                float topX = x + dirX * lean;
                float topZ = z + dirZ * lean;
                float midY = baseY + bladeHeight * 0.58f;
                float topY = baseY + bladeHeight;
                float midWidth = width * (0.60f + random.nextFloat() * 0.10f);
                float topWidth = width * 0.055f;

                float baseLX = x - sideX * width;
                float baseLZ = z - sideZ * width;
                float baseRX = x + sideX * width;
                float baseRZ = z + sideZ * width;
                float midLX = midX - sideX * midWidth;
                float midLZ = midZ - sideZ * midWidth;
                float midRX = midX + sideX * midWidth;
                float midRZ = midZ + sideZ * midWidth;
                float topLX = topX - sideX * topWidth;
                float topLZ = topZ - sideZ * topWidth;
                float topRX = topX + sideX * topWidth;
                float topRZ = topZ + sideZ * topWidth;

                float nx = dirX * 0.72f;
                float nz = dirZ * 0.72f;
                cursor = appendTriangleAdvanced(vertices, cursor,
                        baseLX, baseY, baseLZ, baseRX, baseY, baseRZ,
                        midLX, midY, midLZ, nx, 0.34f, nz,
                        baseR, baseG, baseB, 0f, 0.010f,
                        baseR, baseG, baseB, 0f, 0.010f,
                        midR, midG, midB, 0.46f, 0.040f);
                cursor = appendTriangleAdvanced(vertices, cursor,
                        baseRX, baseY, baseRZ, midRX, midY, midRZ,
                        midLX, midY, midLZ, nx, 0.34f, nz,
                        baseR, baseG, baseB, 0f, 0.010f,
                        midR, midG, midB, 0.46f, 0.040f,
                        midR, midG, midB, 0.46f, 0.040f);
                cursor = appendTriangleAdvanced(vertices, cursor,
                        midLX, midY, midLZ, midRX, midY, midRZ,
                        topLX, topY, topLZ, nx, 0.34f, nz,
                        midR, midG, midB, 0.46f, 0.040f,
                        midR, midG, midB, 0.46f, 0.040f,
                        tipR, tipG, tipB, 1f, 0.12f);
                cursor = appendTriangleAdvanced(vertices, cursor,
                        midRX, midY, midRZ, topRX, topY, topRZ,
                        topLX, topY, topLZ, nx, 0.34f, nz,
                        midR, midG, midB, 0.46f, 0.040f,
                        tipR, tipG, tipB, 1f, 0.12f,
                        tipR, tipG, tipB, 1f, 0.12f);
            }
        }

        grassVertexCount = cursor / FLOATS_PER_VERTEX;
        if (cursor != vertices.length) {
            throw new IllegalStateException("Grass buffer size mismatch: wrote "
                    + grassVertexCount + " vertices, reserved "
                    + (vertices.length / FLOATS_PER_VERTEX) + ".");
        }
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
                        + MOSS_PATCH_COUNT * 6 * 3
                        + TREE_COUNT * 150
                        + FERN_COUNT * 42
                        + FLOWER_COUNT * 30
                        + STREAM_SEGMENTS * STREAM_WATER_VERTICES_PER_SEGMENT
                        + STREAM_SEGMENTS * STREAM_BANK_VERTICES_PER_SEGMENT
                        + STREAM_RIPPLE_COUNT * 6
                        + CREEK_PEBBLE_COUNT * CREEK_PEBBLE_VERTICES_PER_OBJECT
                        + ROCK_COUNT * ROCK_MOSS_VERTICES_PER_ROCK
                        + FALLEN_LOG_COUNT * LOG_VERTICES_PER_OBJECT
                        + LEAF_LITTER_COUNT * LEAF_VERTICES_PER_OBJECT
                        + TWIG_COUNT * TWIG_VERTICES_PER_OBJECT
                        + TREE_COUNT * TREE_ROOT_VERTICES_PER_TREE
                        + TREE_COUNT * TREE_SHADOW_WEDGES * 3
                        + ROCK_COUNT * ROCK_SHADOW_WEDGES * 3
                        + FALLEN_LOG_COUNT * LOG_SHADOW_WEDGES * 3;
        float[] vertices = new float[vertexCapacity * FLOATS_PER_VERTEX];
        int cursor = 0;
        Random random = new Random(0x4E41545552414C31L);
        float half = MAP_SIZE * 0.5f - 1.0f;
        int avoidCapacity = ROCK_COUNT + SHRUB_COUNT + TREE_COUNT + FERN_COUNT
                + FLOWER_COUNT + FALLEN_LOG_COUNT;
        sceneryAvoidX = new float[avoidCapacity];
        sceneryAvoidZ = new float[avoidCapacity];
        sceneryAvoidRadius = new float[avoidCapacity];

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
            // A small moss fleck sits directly on one upper rock facet.
            int mossSide = random.nextInt(8);
            int mossNext = (mossSide + 1) & 7;
            float moss0X = upperX[mossSide] * 0.46f + upperX[mossNext] * 0.12f + topX * 0.42f;
            float moss0Y = upperY[mossSide] * 0.46f + upperY[mossNext] * 0.12f + topY * 0.42f + 0.010f;
            float moss0Z = upperZ[mossSide] * 0.46f + upperZ[mossNext] * 0.12f + topZ * 0.42f;
            float moss1X = upperX[mossSide] * 0.12f + upperX[mossNext] * 0.46f + topX * 0.42f;
            float moss1Y = upperY[mossSide] * 0.12f + upperY[mossNext] * 0.46f + topY * 0.42f + 0.010f;
            float moss1Z = upperZ[mossSide] * 0.12f + upperZ[mossNext] * 0.46f + topZ * 0.42f;
            float moss2X = upperX[mossSide] * 0.24f + upperX[mossNext] * 0.24f + topX * 0.52f;
            float moss2Y = upperY[mossSide] * 0.24f + upperY[mossNext] * 0.24f + topY * 0.52f + 0.010f;
            float moss2Z = upperZ[mossSide] * 0.24f + upperZ[mossNext] * 0.24f + topZ * 0.52f;
            float mossTone = 0.84f + random.nextFloat() * 0.28f;
            cursor = appendTriangle(vertices, cursor,
                    moss0X, moss0Y, moss0Z,
                    moss1X, moss1Y, moss1Z,
                    moss2X, moss2Y, moss2Z,
                    0.04f, 0.98f, 0.12f,
                    0.026f * mossTone, 0.105f * mossTone, 0.035f * mossTone,
                    0f, 0.008f);

            cursor = appendSoftGroundShadow(vertices, cursor,
                    x + radius * 0.10f, z - radius * 0.08f,
                    radius * 1.42f, radius * 1.18f,
                    rotation, ROCK_SHADOW_WEDGES, 0.50f);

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


        // Natural conifers: tapered bark, two low branch forks, and irregular foliage tiers.
        int treeAvoidStart = ROCK_COUNT + SHRUB_COUNT;
        int placedTrees = 0;
        for (int tree = 0; tree < TREE_COUNT; tree++) {
            float x = 0f;
            float z = 0f;
            for (int attempt = 0; attempt < 18; attempt++) {
                float angle = random.nextFloat() * 6.2831853f;
                float radial = 22f + random.nextFloat() * 16f;
                x = (float) Math.cos(angle) * radial;
                z = (float) Math.sin(angle) * radial;
                if (!isNearSceneryRange(x, z, treeAvoidStart + placedTrees)
                        && Math.abs(x - streamCenterX(z)) > 3.1f) {
                    break;
                }
            }

            float treeScale = 0.78f + random.nextFloat() * 0.62f;
            float treeHeight = (2.55f + random.nextFloat() * 1.55f) * treeScale;
            float baseY = terrainHeight(x, z) + 0.025f;
            int avoidIndex = treeAvoidStart + tree;
            sceneryAvoidX[avoidIndex] = x;
            sceneryAvoidZ[avoidIndex] = z;
            sceneryAvoidRadius[avoidIndex] = 1.40f * treeScale + 0.40f;
            placedTrees++;

            float trunkRadius = 0.13f * treeScale;
            float trunkTopRadius = trunkRadius * 0.58f;
            float trunkHeight = treeHeight * 0.62f;
            float trunkTone = 0.88f + random.nextFloat() * 0.24f;
            for (int side = 0; side < 8; side++) {
                float a0 = side * (6.2831853f / 8f);
                float a1 = (side + 1) * (6.2831853f / 8f);
                float x0 = x + (float) Math.cos(a0) * trunkRadius;
                float z0 = z + (float) Math.sin(a0) * trunkRadius;
                float x1 = x + (float) Math.cos(a1) * trunkRadius;
                float z1 = z + (float) Math.sin(a1) * trunkRadius;
                float tx0 = x + (float) Math.cos(a0) * trunkTopRadius;
                float tz0 = z + (float) Math.sin(a0) * trunkTopRadius;
                float tx1 = x + (float) Math.cos(a1) * trunkTopRadius;
                float tz1 = z + (float) Math.sin(a1) * trunkTopRadius;
                float nx = (float) Math.cos((a0 + a1) * 0.5f);
                float nz = (float) Math.sin((a0 + a1) * 0.5f);
                float barkShade = trunkTone * (0.80f + random.nextFloat() * 0.24f);
                cursor = appendTriangle(vertices, cursor,
                        x0, baseY, z0, x1, baseY, z1,
                        tx0, baseY + trunkHeight, tz0,
                        nx, 0.30f, nz,
                        0.090f * barkShade, 0.068f * barkShade, 0.046f * barkShade,
                        0.018f, 0.002f);
                cursor = appendTriangle(vertices, cursor,
                        x1, baseY, z1, tx1, baseY + trunkHeight, tz1,
                        tx0, baseY + trunkHeight, tz0,
                        nx, 0.30f, nz,
                        0.078f * barkShade, 0.060f * barkShade, 0.042f * barkShade,
                        0.018f, 0.002f);
            }

            // Six low root buttresses spread from the trunk and follow terrain height.
            for (int root = 0; root < 6; root++) {
                float angle = root * (6.2831853f / 6f) + random.nextFloat() * 0.18f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float rootLength = treeScale * (0.42f + random.nextFloat() * 0.22f);
                float rootWidth = trunkRadius * (1.05f + random.nextFloat() * 0.38f);
                float innerY = baseY + 0.025f;
                float midX = x + dirX * rootLength * 0.62f;
                float midZ = z + dirZ * rootLength * 0.62f;
                float midY = terrainHeight(midX, midZ) + 0.055f;
                float tipX = x + dirX * rootLength;
                float tipZ = z + dirZ * rootLength;
                float tipY = terrainHeight(tipX, tipZ) + 0.018f;
                float leftX = midX + sideX * rootWidth;
                float leftZ = midZ + sideZ * rootWidth;
                float rightX = midX - sideX * rootWidth;
                float rightZ = midZ - sideZ * rootWidth;
                float rootShade = 0.82f + random.nextFloat() * 0.25f;

                cursor = appendTriangle(vertices, cursor,
                        x, innerY, z, leftX, midY, leftZ, tipX, tipY, tipZ,
                        dirX * 0.30f, 0.88f, dirZ * 0.30f,
                        0.084f * rootShade, 0.064f * rootShade,
                        0.044f * rootShade, 0f, 0.002f);
                cursor = appendTriangle(vertices, cursor,
                        x, innerY, z, tipX, tipY, tipZ, rightX, midY, rightZ,
                        dirX * 0.30f, 0.88f, dirZ * 0.30f,
                        0.072f * rootShade, 0.056f * rootShade,
                        0.040f * rootShade, 0f, 0.002f);
            }

            // Two irregular branch forks break the plain trunk silhouette.
            for (int branch = 0; branch < 2; branch++) {
                float angle = random.nextFloat() * 6.2831853f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float branchY = baseY + trunkHeight * (0.54f + branch * 0.20f);
                float reach = treeScale * (0.48f + random.nextFloat() * 0.18f);
                float branchTipX = x + dirX * reach;
                float branchTipZ = z + dirZ * reach;
                float branchTipY = branchY + reach * 0.56f;
                float branchWidth = 0.045f * treeScale;
                float branchMidX = (x + branchTipX) * 0.5f;
                float branchMidZ = (z + branchTipZ) * 0.5f;
                float branchMidY = (branchY + branchTipY) * 0.5f;
                float nx = dirX * 0.48f;
                float nz = dirZ * 0.48f;
                cursor = appendTriangle(vertices, cursor,
                        x - sideX * branchWidth, branchY, z - sideZ * branchWidth,
                        x + sideX * branchWidth, branchY, z + sideZ * branchWidth,
                        branchTipX, branchTipY, branchTipZ,
                        nx, 0.72f, nz,
                        0.080f, 0.115f, 0.052f, 0.12f, 0.006f);
                cursor = appendTriangle(vertices, cursor,
                        x - sideX * branchWidth, branchY, z - sideZ * branchWidth,
                        branchTipX, branchTipY, branchTipZ,
                        branchMidX + sideX * branchWidth * 0.62f,
                        branchMidY + branchWidth, branchMidZ + sideZ * branchWidth * 0.62f,
                        nx, 0.72f, nz,
                        0.060f, 0.095f, 0.045f, 0.12f, 0.006f);
            }

            // Three asymmetric 10-sided foliage tiers create softer, broken edges.
            for (int tier = 0; tier < 3; tier++) {
                float tierBase = baseY + treeHeight * (0.18f + tier * 0.225f);
                float tierHeight = treeHeight * (0.51f - tier * 0.055f);
                float canopyRadius = treeScale * (1.08f - tier * 0.23f);
                float apexX = x + (random.nextFloat() - 0.5f) * 0.15f * treeScale;
                float apexZ = z + (random.nextFloat() - 0.5f) * 0.15f * treeScale;
                float apexY = tierBase + tierHeight;
                float phase = random.nextFloat() * 6.2831853f;
                for (int side = 0; side < 10; side++) {
                    float angle0 = phase + side * (6.2831853f / 10f);
                    float angle1 = phase + (side + 1) * (6.2831853f / 10f);
                    float irregular0 = 0.82f + random.nextFloat() * 0.34f;
                    float irregular1 = 0.82f + random.nextFloat() * 0.34f;
                    float x0 = x + (float) Math.cos(angle0) * canopyRadius * irregular0;
                    float z0 = z + (float) Math.sin(angle0) * canopyRadius * irregular0;
                    float x1 = x + (float) Math.cos(angle1) * canopyRadius * irregular1;
                    float z1 = z + (float) Math.sin(angle1) * canopyRadius * irregular1;
                    float y0 = tierBase + (random.nextFloat() - 0.5f) * 0.12f * treeScale;
                    float y1 = tierBase + (random.nextFloat() - 0.5f) * 0.12f * treeScale;
                    float middle = (angle0 + angle1) * 0.5f;
                    float shade = 0.76f + random.nextFloat() * 0.34f;
                    float tierTint = 1f - tier * 0.075f;
                    cursor = appendTriangle(vertices, cursor,
                            x0, y0, z0, x1, y1, z1,
                            apexX, apexY, apexZ,
                            (float) Math.cos(middle) * 0.58f, 0.52f,
                            (float) Math.sin(middle) * 0.58f,
                            0.032f * shade, 0.128f * shade * tierTint,
                            0.050f * shade, 0.12f + tier * 0.025f,
                            0.018f + tier * 0.008f);
                }
            }
            // A soft offset contact shadow anchors the trunk and canopy to the ground.
            cursor = appendSoftGroundShadow(vertices, cursor,
                    x + treeScale * 0.30f, z - treeScale * 0.24f,
                    treeScale * 1.05f, treeScale * 1.42f,
                    0.38f, TREE_SHADOW_WEDGES, 0.58f);

        }


        // Ferns occupy open patches beside the stream and under the tree line.
        int fernAvoidStart = treeAvoidStart + TREE_COUNT;
        int placedFerns = 0;
        for (int fern = 0; fern < FERN_COUNT; fern++) {
            float x = 0f;
            float z = 0f;
            for (int attempt = 0; attempt < 14; attempt++) {
                x = (random.nextFloat() * 2f - 1f) * (half - 1.2f);
                z = (random.nextFloat() * 2f - 1f) * (half - 1.2f);
                if (!isNearSceneryRange(x, z, fernAvoidStart + placedFerns)
                        && Math.abs(x - streamCenterX(z)) > 1.8f) {
                    break;
                }
            }
            float plantScale = 0.78f + random.nextFloat() * 0.62f;
            float baseY = terrainHeight(x, z) + 0.020f;
            int avoidIndex = fernAvoidStart + fern;
            sceneryAvoidX[avoidIndex] = x;
            sceneryAvoidZ[avoidIndex] = z;
            sceneryAvoidRadius[avoidIndex] = 0.46f * plantScale;
            placedFerns++;

            for (int frond = 0; frond < 7; frond++) {
                float angle = frond * (6.2831853f / 7f) + random.nextFloat() * 0.22f;
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float frondLength = (0.48f + random.nextFloat() * 0.42f) * plantScale;
                float frondRise = (0.19f + random.nextFloat() * 0.19f) * plantScale;
                float midX = x + dirX * frondLength * 0.54f;
                float midZ = z + dirZ * frondLength * 0.54f;
                float midY = baseY + frondRise * 0.68f;
                float tipX = x + dirX * frondLength;
                float tipZ = z + dirZ * frondLength;
                float tipY = baseY + frondRise;
                float leafWidth = (0.060f + random.nextFloat() * 0.035f) * plantScale;
                float leftX = midX - sideX * leafWidth;
                float leftZ = midZ - sideZ * leafWidth;
                float rightX = midX + sideX * leafWidth;
                float rightZ = midZ + sideZ * leafWidth;
                float shade = 0.88f + random.nextFloat() * 0.22f;
                cursor = appendTriangle(vertices, cursor,
                        x, baseY, z, leftX, midY, leftZ, tipX, tipY, tipZ,
                        dirX * 0.24f, 0.91f, dirZ * 0.24f,
                        0.050f * shade, 0.205f * shade, 0.060f * shade,
                        0.38f, 0.055f);
                cursor = appendTriangle(vertices, cursor,
                        x, baseY, z, tipX, tipY, tipZ, rightX, midY, rightZ,
                        dirX * 0.24f, 0.91f, dirZ * 0.24f,
                        0.065f * shade, 0.245f * shade, 0.075f * shade,
                        0.52f, 0.075f);
            }
        }

        // Small flower heads add restrained cyan, pale-lime and warm pollen accents.
        int flowerAvoidStart = fernAvoidStart + FERN_COUNT;
        for (int flower = 0; flower < FLOWER_COUNT; flower++) {
            float x = 0f;
            float z = 0f;
            for (int attempt = 0; attempt < 10; attempt++) {
                x = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
                z = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
                if (Math.abs(x - streamCenterX(z)) > 1.65f
                        && !isNearSceneryRange(x, z, flowerAvoidStart)) {
                    break;
                }
            }
            int avoidIndex = flowerAvoidStart + flower;
            sceneryAvoidX[avoidIndex] = x;
            sceneryAvoidZ[avoidIndex] = z;
            sceneryAvoidRadius[avoidIndex] = 0.20f;

            float baseY = terrainHeight(x, z) + 0.018f;
            float stemHeight = 0.25f + random.nextFloat() * 0.20f;
            float lean = (random.nextFloat() - 0.5f) * 0.10f;
            float stemWidth = 0.014f + random.nextFloat() * 0.008f;
            cursor = appendTriangle(vertices, cursor,
                    x - stemWidth, baseY, z,
                    x + stemWidth, baseY, z,
                    x + lean, baseY + stemHeight, z + lean * 0.4f,
                    0.0f, 1.0f, 0.0f,
                    0.045f, 0.19f, 0.055f,
                    0.12f, 0.035f);

            float centerX = x + lean;
            float centerZ = z + lean * 0.4f;
            float centerY = baseY + stemHeight;
            float petalRadius = 0.070f + random.nextFloat() * 0.035f;
            int flowerType = random.nextInt(3);
            float petalR = flowerType == 0 ? 0.22f : (flowerType == 1 ? 0.30f : 0.43f);
            float petalG = flowerType == 0 ? 0.43f : (flowerType == 1 ? 0.39f : 0.39f);
            float petalB = flowerType == 0 ? 0.34f : (flowerType == 1 ? 0.19f : 0.20f);
            float flowerShade = 0.86f + random.nextFloat() * 0.24f;
            for (int petal = 0; petal < 5; petal++) {
                float angle = petal * (6.2831853f / 5f);
                float dirX = (float) Math.cos(angle);
                float dirZ = (float) Math.sin(angle);
                float sideX = -dirZ;
                float sideZ = dirX;
                float innerX = centerX + dirX * petalRadius * 0.20f;
                float innerZ = centerZ + dirZ * petalRadius * 0.20f;
                float outerX = centerX + dirX * petalRadius;
                float outerZ = centerZ + dirZ * petalRadius;
                float petalWidth = petalRadius * 0.48f;
                cursor = appendTriangle(vertices, cursor,
                        innerX - sideX * petalWidth, centerY + 0.006f, innerZ - sideZ * petalWidth,
                        innerX + sideX * petalWidth, centerY + 0.006f, innerZ + sideZ * petalWidth,
                        outerX, centerY - 0.004f, outerZ,
                        0f, 0.95f, 0f,
                        petalR * flowerShade, petalG * flowerShade, petalB * flowerShade,
                        0.04f, 0.24f);
            }
            // Four tiny pollen facets form the flower center.
            float pollenRadius = 0.024f;
            float pollenR = flowerType == 2 ? 0.52f : 0.48f;
            float pollenG = flowerType == 2 ? 0.40f : 0.48f;
            float pollenB = 0.20f;
            for (int facet = 0; facet < 4; facet++) {
                float a0 = facet * (6.2831853f / 4f);
                float a1 = (facet + 1) * (6.2831853f / 4f);
                cursor = appendTriangle(vertices, cursor,
                        centerX, centerY + 0.012f, centerZ,
                        centerX + (float) Math.cos(a0) * pollenRadius,
                        centerY + 0.010f,
                        centerZ + (float) Math.sin(a0) * pollenRadius,
                        centerX + (float) Math.cos(a1) * pollenRadius,
                        centerY + 0.010f,
                        centerZ + (float) Math.sin(a1) * pollenRadius,
                        0f, 1f, 0f,
                        pollenR * flowerShade, pollenG * flowerShade,
                        pollenB * flowerShade, 0.02f, 0.30f);
            }
        }

        // Fallen logs rest naturally in the outer meadow and forest edge.
        int logAvoidStart = flowerAvoidStart + FLOWER_COUNT;
        for (int log = 0; log < FALLEN_LOG_COUNT; log++) {
            float x = 0f;
            float z = 0f;
            float angle = random.nextFloat() * 6.2831853f;
            float logLength = 1.8f + random.nextFloat() * 2.6f;
            float radius = 0.105f + random.nextFloat() * 0.075f;
            float dirX = (float) Math.cos(angle);
            float dirZ = (float) Math.sin(angle);
            boolean accepted = false;

            for (int attempt = 0; attempt < 20; attempt++) {
                float placementAngle = random.nextFloat() * 6.2831853f;
                float radial = 13f + random.nextFloat() * 23f;
                x = (float) Math.cos(placementAngle) * radial;
                z = (float) Math.sin(placementAngle) * radial;
                angle = random.nextFloat() * 6.2831853f;
                dirX = (float) Math.cos(angle);
                dirZ = (float) Math.sin(angle);
                float startX = x - dirX * logLength * 0.5f;
                float startZ = z - dirZ * logLength * 0.5f;
                float endX = x + dirX * logLength * 0.5f;
                float endZ = z + dirZ * logLength * 0.5f;
                if (Math.abs(x - streamCenterX(z)) > 2.6f
                        && Math.abs(startX - streamCenterX(startZ)) > 2.0f
                        && Math.abs(endX - streamCenterX(endZ)) > 2.0f
                        && !isNearSceneryRange(x, z, logAvoidStart + log)) {
                    accepted = true;
                    break;
                }
            }

            // Deterministic fallback prevents placement failure on crowded seeds.
            if (!accepted) {
                angle = random.nextFloat() * 6.2831853f;
                dirX = (float) Math.cos(angle);
                dirZ = (float) Math.sin(angle);
                x = (log % 2 == 0 ? -1f : 1f) * (25f + (log % 5) * 1.4f);
                z = -31f + log * 2.25f;
            }

            int avoidIndex = logAvoidStart + log;
            sceneryAvoidX[avoidIndex] = x;
            sceneryAvoidZ[avoidIndex] = z;
            sceneryAvoidRadius[avoidIndex] = logLength * 0.58f + radius + 0.30f;

            float startX = x - dirX * logLength * 0.5f;
            float startZ = z - dirZ * logLength * 0.5f;
            float endX = x + dirX * logLength * 0.5f;
            float endZ = z + dirZ * logLength * 0.5f;
            float startY = terrainHeight(startX, startZ) + radius * 0.90f;
            float endY = terrainHeight(endX, endZ) + radius * 0.90f;
            float sideX = -dirZ;
            float sideZ = dirX;
            float barkTone = 0.82f + random.nextFloat() * 0.30f;

            float[] ringStartX = new float[8];
            float[] ringStartY = new float[8];
            float[] ringStartZ = new float[8];
            float[] ringEndX = new float[8];
            float[] ringEndY = new float[8];
            float[] ringEndZ = new float[8];

            for (int side = 0; side < 8; side++) {
                float a = side * (6.2831853f / 8f);
                float radialSide = (float) Math.cos(a);
                float radialUp = (float) Math.sin(a);
                float irregular = 0.88f + random.nextFloat() * 0.24f;
                float localRadius = radius * irregular;
                ringStartX[side] = startX + sideX * radialSide * localRadius;
                ringStartY[side] = startY + radialUp * localRadius;
                ringStartZ[side] = startZ + sideZ * radialSide * localRadius;
                ringEndX[side] = endX + sideX * radialSide * localRadius * 0.94f;
                ringEndY[side] = endY + radialUp * localRadius * 0.94f;
                ringEndZ[side] = endZ + sideZ * radialSide * localRadius * 0.94f;
            }

            // Eight-sided bark cylinder with slight end taper and per-face color variation.
            for (int side = 0; side < 8; side++) {
                int next = (side + 1) & 7;
                float midAngle = (side + 0.5f) * (6.2831853f / 8f);
                float nx = sideX * (float) Math.cos(midAngle);
                float nz = sideZ * (float) Math.cos(midAngle);
                float ny = (float) Math.sin(midAngle);
                float shade = barkTone * (0.78f + random.nextFloat() * 0.34f);
                float barkR = 0.085f * shade;
                float barkG = 0.061f * shade;
                float barkB = 0.041f * shade;

                cursor = appendTriangle(vertices, cursor,
                        ringStartX[side], ringStartY[side], ringStartZ[side],
                        ringEndX[side], ringEndY[side], ringEndZ[side],
                        ringStartX[next], ringStartY[next], ringStartZ[next],
                        nx, ny, nz, barkR, barkG, barkB, 0.01f, 0.002f);
                cursor = appendTriangle(vertices, cursor,
                        ringEndX[side], ringEndY[side], ringEndZ[side],
                        ringEndX[next], ringEndY[next], ringEndZ[next],
                        ringStartX[next], ringStartY[next], ringStartZ[next],
                        nx, ny, nz, barkR * 0.92f, barkG * 0.94f,
                        barkB * 1.05f, 0.01f, 0.002f);
            }

            // Exposed cut ends use alternating muted heartwood wedges.
            for (int side = 0; side < 8; side++) {
                int next = (side + 1) & 7;
                float cutShade = (side % 2 == 0 ? 1.0f : 0.83f) * barkTone;
                cursor = appendTriangle(vertices, cursor,
                        startX, startY, startZ,
                        ringStartX[side], ringStartY[side], ringStartZ[side],
                        ringStartX[next], ringStartY[next], ringStartZ[next],
                        -dirX, 0.0f, -dirZ,
                        0.19f * cutShade, 0.125f * cutShade,
                        0.075f * cutShade, 0f, 0.025f);
                cursor = appendTriangle(vertices, cursor,
                        endX, endY, endZ,
                        ringEndX[next], ringEndY[next], ringEndZ[next],
                        ringEndX[side], ringEndY[side], ringEndZ[side],
                        dirX, 0.0f, dirZ,
                        0.17f * cutShade, 0.112f * cutShade,
                        0.068f * cutShade, 0f, 0.025f);
            }
            cursor = appendSoftGroundShadow(vertices, cursor,
                    x + dirX * logLength * 0.10f,
                    z + dirZ * logLength * 0.10f,
                    logLength * 0.62f, radius * 2.7f,
                    angle, LOG_SHADOW_WEDGES, 0.48f);

        }

        // Small leaf litter breaks up the uniform ground without making it noisy.
        for (int leaf = 0; leaf < LEAF_LITTER_COUNT; leaf++) {
            float x = 0f;
            float z = 0f;
            for (int attempt = 0; attempt < 12; attempt++) {
                x = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
                z = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
                if (Math.abs(x - streamCenterX(z)) > 1.9f
                        && !isNearSceneryRange(x, z, logAvoidStart + FALLEN_LOG_COUNT)) {
                    break;
                }
            }
            float angle = random.nextFloat() * 6.2831853f;
            float dirX = (float) Math.cos(angle);
            float dirZ = (float) Math.sin(angle);
            float sideX = -dirZ;
            float sideZ = dirX;
            float length = 0.14f + random.nextFloat() * 0.20f;
            float width = 0.035f + random.nextFloat() * 0.045f;
            float centerX = x + dirX * length * 0.48f;
            float centerZ = z + dirZ * length * 0.48f;
            float rootY = terrainHeight(x, z) + 0.020f;
            float centerY = terrainHeight(centerX, centerZ) + 0.028f;
            float tipX = x + dirX * length;
            float tipZ = z + dirZ * length;
            float tipY = terrainHeight(tipX, tipZ) + 0.018f;
            float leftX = centerX - sideX * width;
            float leftZ = centerZ - sideZ * width;
            float rightX = centerX + sideX * width;
            float rightZ = centerZ + sideZ * width;
            float tint = random.nextFloat();
            int palette = random.nextInt(4);
            float leafR = palette == 0 ? 0.105f + tint * 0.035f
                    : (palette == 1 ? 0.16f + tint * 0.035f
                    : (palette == 2 ? 0.095f + tint * 0.025f : 0.12f + tint * 0.035f));
            float leafG = palette == 0 ? 0.105f + tint * 0.030f
                    : (palette == 1 ? 0.13f + tint * 0.035f
                    : (palette == 2 ? 0.15f + tint * 0.040f : 0.085f + tint * 0.025f));
            float leafB = 0.045f + tint * 0.025f;
            float shade = 0.84f + random.nextFloat() * 0.30f;

            cursor = appendTriangle(vertices, cursor,
                    x, rootY, z, leftX, centerY, leftZ, tipX, tipY, tipZ,
                    0f, 1f, 0f, leafR * shade, leafG * shade,
                    leafB * shade, 0f, 0.018f);
            cursor = appendTriangle(vertices, cursor,
                    x, rootY, z, tipX, tipY, tipZ, rightX, centerY, rightZ,
                    0f, 1f, 0f, leafR * shade * 0.88f,
                    leafG * shade * 0.92f, leafB * shade,
                    0f, 0.018f);
            cursor = appendTriangle(vertices, cursor,
                    x + dirX * length * 0.13f,
                    terrainHeight(x + dirX * length * 0.13f,
                            z + dirZ * length * 0.13f) + 0.026f,
                    z + dirZ * length * 0.13f,
                    centerX + dirX * length * 0.24f - sideX * 0.006f,
                    centerY + 0.009f,
                    centerZ + dirZ * length * 0.24f - sideZ * 0.006f,
                    tipX - dirX * length * 0.13f,
                    tipY + 0.008f,
                    tipZ - dirZ * length * 0.13f,
                    0f, 1f, 0f, leafR * 0.62f, leafG * 0.62f,
                    leafB * 0.58f, 0f, 0.018f);
        }

        // A few thin broken twigs add small-scale forest-floor variation.
        for (int twig = 0; twig < TWIG_COUNT; twig++) {
            float x = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
            float z = (random.nextFloat() * 2f - 1f) * (half - 0.8f);
            float creekX = streamCenterX(z);
            if (Math.abs(x - creekX) < 1.8f) {
                x += (x < creekX ? -2.1f : 2.1f);
            }
            float angle = random.nextFloat() * 6.2831853f;
            float dirX = (float) Math.cos(angle);
            float dirZ = (float) Math.sin(angle);
            float sideX = -dirZ;
            float sideZ = dirX;
            float length = 0.38f + random.nextFloat() * 0.72f;
            float width = 0.012f + random.nextFloat() * 0.010f;
            float endX = x + dirX * length;
            float endZ = z + dirZ * length;
            float baseY = terrainHeight(x, z) + 0.024f;
            float endY = terrainHeight(endX, endZ) + 0.024f;
            float twigTone = 0.78f + random.nextFloat() * 0.36f;
            float red = 0.095f * twigTone;
            float green = 0.068f * twigTone;
            float blue = 0.044f * twigTone;
            cursor = appendTriangle(vertices, cursor,
                    x - sideX * width, baseY, z - sideZ * width,
                    x + sideX * width, baseY, z + sideZ * width,
                    endX, endY, endZ,
                    0.02f, 0.98f, 0.03f,
                    red, green, blue, 0f, 0.002f);
            cursor = appendTriangle(vertices, cursor,
                    x + sideX * width, baseY, z + sideZ * width,
                    endX + sideX * width * 0.12f,
                    endY + 0.008f,
                    endZ + sideZ * width * 0.12f,
                    endX, endY, endZ,
                    0.02f, 0.98f, 0.03f,
                    red * 0.92f, green * 0.94f, blue * 1.04f,
                    0f, 0.002f);
        }

        // A narrow winding creek is part of the same batch, with animated surface ripples.
        float streamStartZ = -MAP_SIZE * 0.46f;
        float streamStep = MAP_SIZE * 0.92f / STREAM_SEGMENTS;
        for (int segment = 0; segment < STREAM_SEGMENTS; segment++) {
            float z0 = streamStartZ + segment * streamStep;
            float z1 = z0 + streamStep;
            float midZ = (z0 + z1) * 0.5f;
            float centerX0 = streamCenterX(z0);
            float centerX1 = streamCenterX(z1);
            float tangentX = streamCenterX(midZ + 0.10f) - streamCenterX(midZ - 0.10f);
            float tangentLength = (float) Math.sqrt(tangentX * tangentX + 0.20f * 0.20f);
            float perpX = 0.20f / tangentLength;
            float perpZ = -tangentX / tangentLength;
            float halfWidth = 0.92f + 0.15f * (float) Math.sin(segment * 0.19f);
            float lx0 = centerX0 - perpX * halfWidth;
            float lz0 = z0 - perpZ * halfWidth;
            float rx0 = centerX0 + perpX * halfWidth;
            float rz0 = z0 + perpZ * halfWidth;
            float lx1 = centerX1 - perpX * halfWidth;
            float lz1 = z1 - perpZ * halfWidth;
            float rx1 = centerX1 + perpX * halfWidth;
            float rz1 = z1 + perpZ * halfWidth;
            float waterShade = 0.88f + 0.12f * (float) Math.sin(segment * 0.31f);
            float ly0 = terrainHeight(lx0, lz0) + 0.045f;
            float ry0 = terrainHeight(rx0, rz0) + 0.045f;
            float ly1 = terrainHeight(lx1, lz1) + 0.045f;
            float ry1 = terrainHeight(rx1, rz1) + 0.045f;
            float cx0 = centerX0;
            float cz0 = z0;
            float cx1 = centerX1;
            float cz1 = z1;
            float cy0 = terrainHeight(cx0, cz0) + 0.047f;
            float cy1 = terrainHeight(cx1, cz1) + 0.047f;
            float edgeR = 0.018f * waterShade;
            float edgeG = 0.092f * waterShade;
            float edgeB = 0.104f * waterShade;
            float centerR = 0.028f * waterShade;
            float centerG = 0.148f * waterShade;
            float centerB = 0.166f * waterShade;

            // Darker shallow margins and a slightly clearer central channel.
            cursor = appendTriangleAdvanced(vertices, cursor,
                    lx0, ly0, lz0, cx0, cy0, cz0, lx1, ly1, lz1,
                    0f, 1f, 0f,
                    edgeR, edgeG, edgeB, -1f, 0.050f,
                    centerR, centerG, centerB, -1f, 0.075f,
                    edgeR, edgeG, edgeB, -1f, 0.050f);
            cursor = appendTriangleAdvanced(vertices, cursor,
                    cx0, cy0, cz0, cx1, cy1, cz1, lx1, ly1, lz1,
                    0f, 1f, 0f,
                    centerR, centerG, centerB, -1f, 0.075f,
                    centerR, centerG, centerB, -1f, 0.075f,
                    edgeR, edgeG, edgeB, -1f, 0.050f);
            cursor = appendTriangleAdvanced(vertices, cursor,
                    cx0, cy0, cz0, rx0, ry0, rz0, cx1, cy1, cz1,
                    0f, 1f, 0f,
                    centerR, centerG, centerB, -1f, 0.075f,
                    edgeR, edgeG, edgeB, -1f, 0.050f,
                    centerR, centerG, centerB, -1f, 0.075f);
            cursor = appendTriangleAdvanced(vertices, cursor,
                    rx0, ry0, rz0, rx1, ry1, rz1, cx1, cy1, cz1,
                    0f, 1f, 0f,
                    edgeR, edgeG, edgeB, -1f, 0.050f,
                    edgeR, edgeG, edgeB, -1f, 0.050f,
                    centerR, centerG, centerB, -1f, 0.075f);

            // Subtle wet gravel bands connect the stream to the surrounding soil.
            float bankWidth = 0.22f + 0.05f * (float) Math.sin(segment * 0.37f);
            float olx0 = centerX0 - perpX * (halfWidth + bankWidth);
            float olz0 = z0 - perpZ * (halfWidth + bankWidth);
            float orx0 = centerX0 + perpX * (halfWidth + bankWidth);
            float orz0 = z0 + perpZ * (halfWidth + bankWidth);
            float olx1 = centerX1 - perpX * (halfWidth + bankWidth);
            float olz1 = z1 - perpZ * (halfWidth + bankWidth);
            float orx1 = centerX1 + perpX * (halfWidth + bankWidth);
            float orz1 = z1 + perpZ * (halfWidth + bankWidth);
            float oil0 = terrainHeight(olx0, olz0) + 0.014f;
            float oir0 = terrainHeight(orx0, orz0) + 0.014f;
            float oil1 = terrainHeight(olx1, olz1) + 0.014f;
            float oir1 = terrainHeight(orx1, orz1) + 0.014f;
            float wetShade = 0.84f + random.nextFloat() * 0.22f;
            float bankR = 0.060f * wetShade;
            float bankG = 0.085f * wetShade;
            float bankB = 0.073f * wetShade;

            cursor = appendTriangle(vertices, cursor,
                    olx0, oil0, olz0, lx0, terrainHeight(lx0, lz0) + 0.022f, lz0,
                    olx1, oil1, olz1, 0.04f, 0.98f, 0.08f,
                    bankR, bankG, bankB, 0f, 0.002f);
            cursor = appendTriangle(vertices, cursor,
                    lx0, terrainHeight(lx0, lz0) + 0.022f, lz0,
                    lx1, terrainHeight(lx1, lz1) + 0.022f, lz1,
                    olx1, oil1, olz1, 0.04f, 0.98f, 0.08f,
                    bankR * 0.92f, bankG * 0.95f, bankB * 1.02f, 0f, 0.002f);
            cursor = appendTriangle(vertices, cursor,
                    rx0, terrainHeight(rx0, rz0) + 0.022f, rz0,
                    orx0, oir0, orz0,
                    rx1, terrainHeight(rx1, rz1) + 0.022f, rz1,
                    0.04f, 0.98f, 0.08f,
                    bankR * 0.96f, bankG * 0.98f, bankB, 0f, 0.002f);
            cursor = appendTriangle(vertices, cursor,
                    rx1, terrainHeight(rx1, rz1) + 0.022f, rz1,
                    orx0, oir0, orz0,
                    orx1, oir1, orz1,
                    0.04f, 0.98f, 0.08f,
                    bankR, bankG, bankB * 0.95f, 0f, 0.002f);
        }

        for (int ripple = 0; ripple < STREAM_RIPPLE_COUNT; ripple++) {
            float z = streamStartZ + random.nextFloat() * MAP_SIZE * 0.92f;
            float centerX = streamCenterX(z);
            float tangentX = streamCenterX(z + 0.10f) - streamCenterX(z - 0.10f);
            float tangentLength = (float) Math.sqrt(tangentX * tangentX + 0.20f * 0.20f);
            float dirX = tangentX / tangentLength;
            float dirZ = 0.20f / tangentLength;
            float sideX = -dirZ;
            float sideZ = dirX;
            float lateral = (random.nextFloat() - 0.5f) * 1.25f;
            float along = 0.12f + random.nextFloat() * 0.42f;
            float halfWidth = 0.010f + random.nextFloat() * 0.012f;
            float x0 = centerX + sideX * lateral - dirX * along;
            float z0 = z + sideZ * lateral - dirZ * along;
            float x1 = centerX + sideX * lateral + dirX * along;
            float z1 = z + sideZ * lateral + dirZ * along;
            float y0 = terrainHeight(x0, z0) + 0.068f;
            float y1 = terrainHeight(x1, z1) + 0.068f;
            float leftX = (x0 + x1) * 0.5f - sideX * halfWidth;
            float leftZ = (z0 + z1) * 0.5f - sideZ * halfWidth;
            float rightX = (x0 + x1) * 0.5f + sideX * halfWidth;
            float rightZ = (z0 + z1) * 0.5f + sideZ * halfWidth;
            float centerY = (y0 + y1) * 0.5f;
            cursor = appendTriangle(vertices, cursor,
                    x0, y0, z0, x1, y1, z1, leftX, centerY, leftZ,
                    0f, 1f, 0f, 0.080f, 0.245f, 0.245f, -1f, 0.14f);
            cursor = appendTriangle(vertices, cursor,
                    x1, y1, z1, rightX, centerY, rightZ, leftX, centerY, leftZ,
                    0f, 1f, 0f, 0.085f, 0.265f, 0.260f, -1f, 0.16f);
        }

        // Small low-profile pebbles gather along both banks, outside the animated water and wet gravel.
        int creekPebbleStart = cursor;
        for (int pebble = 0; pebble < CREEK_PEBBLE_COUNT; pebble++) {
            float pebbleX = 0f;
            float pebbleZ = 0f;
            float pebbleRotation = 0f;
            boolean accepted = false;

            for (int attempt = 0; attempt < 8; attempt++) {
                float sampleZ = streamStartZ + random.nextFloat() * MAP_SIZE * 0.92f;
                float centerX = streamCenterX(sampleZ);
                float tangentX = streamCenterX(sampleZ + 0.10f) - streamCenterX(sampleZ - 0.10f);
                float tangentLength = (float) Math.sqrt(tangentX * tangentX + 0.20f * 0.20f);
                float perpX = 0.20f / tangentLength;
                float perpZ = -tangentX / tangentLength;
                float bankSide = random.nextBoolean() ? 1f : -1f;
                float lateral = bankSide * (1.72f + random.nextFloat() * 0.86f);
                pebbleX = centerX + perpX * lateral;
                pebbleZ = sampleZ + perpZ * lateral;
                pebbleRotation = random.nextFloat() * 6.2831853f;
                if (!isNearSceneryRange(pebbleX, pebbleZ,
                        logAvoidStart + FALLEN_LOG_COUNT)) {
                    accepted = true;
                    break;
                }
            }

            // The final sampled location is retained as a bounded fallback if a bank is crowded.
            float radiusX = 0.060f + random.nextFloat() * 0.105f;
            float radiusZ = radiusX * (0.44f + random.nextFloat() * 0.48f);
            float centerY = terrainHeight(pebbleX, pebbleZ) + 0.035f;
            float baseR = 0.105f + random.nextFloat() * 0.055f;
            float baseG = 0.128f + random.nextFloat() * 0.060f;
            float baseB = 0.122f + random.nextFloat() * 0.055f;

            for (int side = 0; side < 6; side++) {
                float angle0 = pebbleRotation + side * (6.2831853f / 6f);
                float angle1 = pebbleRotation + (side + 1) * (6.2831853f / 6f);
                float irregular0 = 0.82f + random.nextFloat() * 0.30f;
                float irregular1 = 0.82f + random.nextFloat() * 0.30f;
                float localX0 = (float) Math.cos(angle0) * radiusX * irregular0;
                float localZ0 = (float) Math.sin(angle0) * radiusZ * irregular0;
                float localX1 = (float) Math.cos(angle1) * radiusX * irregular1;
                float localZ1 = (float) Math.sin(angle1) * radiusZ * irregular1;
                float cosRotation = (float) Math.cos(pebbleRotation * 0.37f);
                float sinRotation = (float) Math.sin(pebbleRotation * 0.37f);
                float x0 = pebbleX + localX0 * cosRotation - localZ0 * sinRotation;
                float z0 = pebbleZ + localX0 * sinRotation + localZ0 * cosRotation;
                float x1 = pebbleX + localX1 * cosRotation - localZ1 * sinRotation;
                float z1 = pebbleZ + localX1 * sinRotation + localZ1 * cosRotation;
                float y0 = terrainHeight(x0, z0) + 0.012f;
                float y1 = terrainHeight(x1, z1) + 0.012f;
                float facet = 0.82f + random.nextFloat() * 0.30f;
                cursor = appendTriangle(vertices, cursor,
                        pebbleX, centerY, pebbleZ,
                        x0, y0, z0,
                        x1, y1, z1,
                        0.04f, 0.98f, 0.12f,
                        baseR * facet, baseG * facet, baseB * facet,
                        0f, 0.006f);
            }
        }

        if (cursor - creekPebbleStart
                != CREEK_PEBBLE_COUNT * CREEK_PEBBLE_VERTICES_PER_OBJECT) {
            throw new IllegalStateException("Creek pebble buffer size mismatch.");
        }

        if (cursor != vertices.length) {
            throw new IllegalStateException("Scenery buffer size mismatch: wrote "
                    + cursor / FLOATS_PER_VERTEX + " vertices, reserved "
                    + vertexCapacity + ".");
        }
        sceneryVertexCount = cursor / FLOATS_PER_VERTEX;
        sceneryVbo = uploadFloatBuffer(vertices, GLES20.GL_STATIC_DRAW);
    }

    private boolean isNearScenery(float x, float z) {
        if (Math.abs(x - streamCenterX(z)) < 1.30f) return true;
        if (sceneryAvoidX == null) return false;
        for (int i = 0; i < sceneryAvoidX.length; i++) {
            float dx = x - sceneryAvoidX[i];
            float dz = z - sceneryAvoidZ[i];
            float radius = sceneryAvoidRadius[i];
            if (dx * dx + dz * dz < radius * radius) return true;
        }
        return false;
    }

    private boolean isNearSceneryRange(float x, float z, int count) {
        if (Math.abs(x - streamCenterX(z)) < 1.55f) return true;
        if (sceneryAvoidX == null) return false;
        int limit = Math.min(count, sceneryAvoidX.length);
        for (int i = 0; i < limit; i++) {
            float dx = x - sceneryAvoidX[i];
            float dz = z - sceneryAvoidZ[i];
            float radius = sceneryAvoidRadius[i] + 0.45f;
            if (dx * dx + dz * dz < radius * radius) return true;
        }
        return false;
    }

    private static float streamCenterX(float z) {
        return -9.0f + 4.5f * (float) Math.sin(z * 0.085f)
                + 1.1f * (float) Math.sin(z * 0.21f);
    }

    private int appendSoftGroundShadow(float[] target, int offset,
                                       float centerX, float centerZ,
                                       float radiusX, float radiusZ,
                                       float rotation, int wedges,
                                       float strength) {
        float centerY = terrainHeight(centerX, centerZ) + 0.010f;
        float centerR = 0.070f * (1f - strength);
        float centerG = 0.145f * (1f - strength);
        float centerB = 0.082f * (1f - strength);
        float edgeR = 0.070f;
        float edgeG = 0.145f;
        float edgeB = 0.082f;

        for (int wedge = 0; wedge < wedges; wedge++) {
            float angle0 = rotation + wedge * (6.2831853f / wedges);
            float angle1 = rotation + (wedge + 1) * (6.2831853f / wedges);
            float irregular0 = 0.92f + 0.08f * (float) Math.sin(wedge * 1.71f + 0.4f);
            float irregular1 = 0.92f + 0.08f * (float) Math.sin((wedge + 1) * 1.71f + 0.4f);
            float x0 = centerX + (float) Math.cos(angle0) * radiusX * irregular0;
            float z0 = centerZ + (float) Math.sin(angle0) * radiusZ * irregular0;
            float x1 = centerX + (float) Math.cos(angle1) * radiusX * irregular1;
            float z1 = centerZ + (float) Math.sin(angle1) * radiusZ * irregular1;
            float y0 = terrainHeight(x0, z0) + 0.010f;
            float y1 = terrainHeight(x1, z1) + 0.010f;

            offset = appendTriangleAdvanced(target, offset,
                    centerX, centerY, centerZ,
                    x0, y0, z0,
                    x1, y1, z1,
                    0f, 1f, 0f,
                    centerR, centerG, centerB, -3f, 0f,
                    edgeR, edgeG, edgeB, -3f, 0f,
                    edgeR, edgeG, edgeB, -3f, 0f);
        }
        return offset;
    }

    private int appendTriangleAdvanced(float[] target, int offset,
                                        float ax, float ay, float az,
                                        float bx, float by, float bz,
                                        float cx, float cy, float cz,
                                        float nx, float ny, float nz,
                                        float ar, float ag, float ab, float aw, float aglow,
                                        float br, float bg, float bb, float bw, float bglow,
                                        float cr, float cg, float cb, float cw, float cglow) {
        float normalLength = length3(nx, ny, nz);
        if (normalLength < 0.0001f) normalLength = 1f;
        nx /= normalLength;
        ny /= normalLength;
        nz /= normalLength;
        offset = putVertex(target, offset, ax, ay, az, nx, ny, nz,
                ar, ag, ab, aw, aglow);
        offset = putVertex(target, offset, bx, by, bz, nx, ny, nz,
                br, bg, bb, bw, bglow);
        offset = putVertex(target, offset, cx, cy, cz, nx, ny, nz,
                cr, cg, cb, cw, cglow);
        return offset;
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
        checkGlError("buildSpores");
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
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Cannot upload an empty vertex buffer.");
        }
        long byteCount = (long) data.length * 4L;
        if (byteCount > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Vertex buffer exceeds the GLES2 byte limit.");
        }

        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        if (ids[0] == 0) {
            throw new IllegalStateException("OpenGL could not allocate a vertex buffer.");
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]);
        try {
            FloatBuffer buffer = makeFloatBuffer(data);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, (int) byteCount, buffer, usage);
            checkGlError("uploadFloatBuffer");
        } catch (RuntimeException error) {
            GLES20.glDeleteBuffers(1, ids, 0);
            throw error;
        } catch (OutOfMemoryError error) {
            GLES20.glDeleteBuffers(1, ids, 0);
            throw error;
        } finally {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        }
        return ids[0];
    }

    private static void checkGlError(String operation) {
        int error = GLES20.glGetError();
        if (error != GLES20.GL_NO_ERROR) {
            throw new IllegalStateException(operation + " failed with GLES error 0x"
                    + Integer.toHexString(error) + ".");
        }
    }

    private int uploadShortBuffer(short[] data, int usage) {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Cannot upload an empty index buffer.");
        }
        long byteCount = (long) data.length * 2L;
        if (byteCount > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Index buffer exceeds the GLES2 byte limit.");
        }

        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        if (ids[0] == 0) {
            throw new IllegalStateException("OpenGL could not allocate an index buffer.");
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[0]);
        try {
            ShortBuffer buffer = ByteBuffer.allocateDirect((int) byteCount)
                    .order(ByteOrder.nativeOrder()).asShortBuffer();
            buffer.put(data).position(0);
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, (int) byteCount,
                    buffer, usage);
            checkGlError("uploadShortBuffer");
        } catch (RuntimeException error) {
            GLES20.glDeleteBuffers(1, ids, 0);
            throw error;
        } catch (OutOfMemoryError error) {
            GLES20.glDeleteBuffers(1, ids, 0);
            throw error;
        } finally {
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
        }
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
        int fragment;
        try {
            fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        } catch (RuntimeException error) {
            GLES20.glDeleteShader(vertex);
            throw error;
        }

        int program = GLES20.glCreateProgram();
        if (program == 0) {
            GLES20.glDeleteShader(vertex);
            GLES20.glDeleteShader(fragment);
            throw new IllegalStateException("OpenGL could not create a shader program.");
        }

        GLES20.glAttachShader(program, vertex);
        GLES20.glAttachShader(program, fragment);
        GLES20.glLinkProgram(program);
        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(program);
            GLES20.glDeleteProgram(program);
            GLES20.glDeleteShader(vertex);
            GLES20.glDeleteShader(fragment);
            throw new IllegalStateException("Shader link failed: " + log);
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);
        return program;
    }

    private static int compileShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        if (shader == 0) {
            throw new IllegalStateException("OpenGL could not allocate a shader object.");
        }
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
