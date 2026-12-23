package com.abolfazl.avatarstudio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.abolfazl.avatarstudio.AvatarCatalog
import com.abolfazl.avatarstudio.AvatarLook
import com.abolfazl.avatarstudio.MotionPreset
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import io.github.sceneview.SceneScope
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.rememberModelInstance
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AvatarStage(
    look: AvatarLook,
    motion: MotionPreset,
    useStickWarModel: Boolean,
    stickWarVariant: Int,
    archerAnimation: String,
    modifier: Modifier = Modifier
) {
    if (useStickWarModel) {
        StickWarModelStage(stickWarVariant, archerAnimation, modifier)
    } else {
        ProceduralAvatarStage(look, motion, modifier)
    }
}

@Composable
private fun ProceduralAvatarStage(look: AvatarLook, motion: MotionPreset, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "avatar-motion")
    val duration = when (motion) {
        MotionPreset.RUN -> 520
        MotionPreset.DANCE -> 920
        MotionPreset.JUMP -> 1050
        else -> 1500
    }
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "movement-phase"
    )

    SceneView(
        modifier = modifier,
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false,
        autoCenterContent = true,
        autoFitContent = true
    ) {
        val skinMaterial = remember(materialLoader, look.skinTone) {
            materialLoader.createColorInstance(Color(AvatarCatalog.skinTones[look.skinTone].argb), roughness = 0.82f)
        }
        val hairMaterial = remember(materialLoader, look.hairColor) {
            materialLoader.createColorInstance(Color(AvatarCatalog.hairColors[look.hairColor].argb), roughness = 0.68f)
        }
        val eyeMaterial = remember(materialLoader, look.eyeColor) {
            materialLoader.createColorInstance(Color(AvatarCatalog.eyeColors[look.eyeColor].argb), roughness = 0.38f)
        }
        val outfitMaterial = remember(materialLoader, look.outfitColor) {
            materialLoader.createColorInstance(Color(AvatarCatalog.outfitColors[look.outfitColor].argb), roughness = 0.72f)
        }
        val accentMaterial = remember(materialLoader, look.outfitStyle, look.outfitColor) {
            val accent = if (look.outfitStyle == 2 || look.outfitStyle == 3) Color(0xFFD6B46A) else Color(0xFF26334B)
            materialLoader.createColorInstance(accent, metallic = 0.25f, roughness = 0.48f)
        }
        val whiteMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(Color(0xFFFFF8EE), roughness = 0.35f)
        }
        val shoeMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(Color(0xFF222733), roughness = 0.78f)
        }
        val mouthMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(Color(0xFF7C3D42), roughness = 0.65f)
        }
        val platformMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(Color(0xFF283247), metallic = 0.18f, roughness = 0.7f)
        }

        LightNode(
            type = LightManager.Type.DIRECTIONAL,
            intensity = 115000f,
            direction = Direction(0.2f, -1.0f, -0.7f)
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 4800f,
            position = Position(-1.6f, 2.4f, 2.0f),
            color = io.github.sceneview.math.Color(0.76f, 0.84f, 1.0f)
        )
        CylinderNode(
            radius = 0.58f,
            height = 0.065f,
            materialInstance = platformMaterial,
            position = Position(y = -0.08f)
        )

        ProceduralAvatarRig(
            look = look,
            motion = motion,
            phase = phase,
            skinMaterial = skinMaterial,
            hairMaterial = hairMaterial,
            eyeMaterial = eyeMaterial,
            outfitMaterial = outfitMaterial,
            accentMaterial = accentMaterial,
            whiteMaterial = whiteMaterial,
            shoeMaterial = shoeMaterial,
            mouthMaterial = mouthMaterial
        )
    }
}

@Composable
private fun StickWarModelStage(variantIndex: Int, animation: String, modifier: Modifier) {
    var loaded by remember { mutableStateOf(false) }
    val variant = AvatarCatalog.stickWarVariants[variantIndex.coerceIn(0, AvatarCatalog.stickWarVariants.lastIndex)]

    Box(modifier = modifier.background(Color(0xFF111827))) {
        SceneView(
            modifier = Modifier.fillMaxSize(),
            surfaceType = SurfaceType.TextureSurface,
            isOpaque = false,
            autoCenterContent = true,
            autoFitContent = true
        ) {
            val instance = rememberModelInstance(modelLoader, variant.assetPath)
            SideEffect { loaded = instance != null }
            instance?.let {
                ModelNode(
                    modelInstance = it,
                    autoAnimate = false,
                    animationName = animation,
                    animationLoop = true,
                    animationSpeed = 1.0f
                )
            }
            LightNode(
                type = LightManager.Type.DIRECTIONAL,
                intensity = 120000f,
                direction = Direction(0.2f, -1.0f, -0.8f)
            )
        }

        if (!loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF9FB8FF))
                Text("در حال بارگذاری مدل سه‌بعدی…", color = Color.White, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun SceneScope.ProceduralAvatarRig(
    look: AvatarLook,
    motion: MotionPreset,
    phase: Float,
    skinMaterial: MaterialInstance,
    hairMaterial: MaterialInstance,
    eyeMaterial: MaterialInstance,
    outfitMaterial: MaterialInstance,
    accentMaterial: MaterialInstance,
    whiteMaterial: MaterialInstance,
    shoeMaterial: MaterialInstance,
    mouthMaterial: MaterialInstance
) {
    val wave = sin(phase.toDouble()).toFloat()
    val secondaryWave = sin((phase + 3.14159f).toDouble()).toFloat()
    val armAmplitude = when (motion) {
        MotionPreset.WALK -> 22f
        MotionPreset.RUN -> 43f
        MotionPreset.JUMP -> 58f
        MotionPreset.DANCE -> 72f
        MotionPreset.IDLE -> 1.5f
    }
    val legAmplitude = when (motion) {
        MotionPreset.WALK -> 24f
        MotionPreset.RUN -> 40f
        MotionPreset.JUMP -> 18f
        MotionPreset.DANCE -> 28f
        MotionPreset.IDLE -> 0.5f
    }
    val leftArm = when (motion) {
        MotionPreset.JUMP -> -72f + wave * 12f
        MotionPreset.DANCE -> 28f + wave * armAmplitude
        else -> wave * armAmplitude
    }
    val rightArm = when (motion) {
        MotionPreset.JUMP -> -68f + secondaryWave * 12f
        MotionPreset.DANCE -> -28f - wave * armAmplitude
        else -> -secondaryWave * armAmplitude
    }
    val leftLeg = if (motion == MotionPreset.IDLE || motion == MotionPreset.JUMP) 0f else wave * legAmplitude
    val rightLeg = if (motion == MotionPreset.IDLE || motion == MotionPreset.JUMP) 0f else -wave * legAmplitude
    val bounce = when (motion) {
        MotionPreset.JUMP -> abs(wave) * 0.27f
        MotionPreset.DANCE -> abs(wave) * 0.055f
        MotionPreset.RUN -> abs(wave) * 0.025f
        else -> abs(wave) * 0.008f
    }
    val torsoTilt = if (motion == MotionPreset.DANCE) wave * 7f else 0f
    val faceScale = when (look.faceShape) {
        1 -> Scale(0.91f, 1.13f, 0.94f)
        2 -> Scale(1.12f, 0.94f, 0.98f)
        else -> Scale(1.0f, 1.02f, 0.96f)
    }

    Node(position = Position(x = -0.12f, y = 0.58f), rotation = Rotation(z = leftLeg)) {
        CapsuleNode(radius = 0.075f, height = 0.46f, materialInstance = outfitMaterial, position = Position(y = -0.21f))
        SphereNode(radius = 0.086f, materialInstance = shoeMaterial, position = Position(y = -0.44f, z = 0.045f), scale = Scale(1.28f, 0.66f, 1.65f))
    }
    Node(position = Position(x = 0.12f, y = 0.58f), rotation = Rotation(z = rightLeg)) {
        CapsuleNode(radius = 0.075f, height = 0.46f, materialInstance = outfitMaterial, position = Position(y = -0.21f))
        SphereNode(radius = 0.086f, materialInstance = shoeMaterial, position = Position(y = -0.44f, z = 0.045f), scale = Scale(1.28f, 0.66f, 1.65f))
    }

    Node(position = Position(y = 0.98f + bounce), rotation = Rotation(z = torsoTilt), scale = Scale(look.bodyWidth, 1.0f, 1.0f)) {
        CapsuleNode(radius = 0.215f, height = 0.58f, materialInstance = outfitMaterial)
        if (look.outfitStyle == 1) {
            SphereNode(radius = 0.18f, materialInstance = outfitMaterial, position = Position(y = 0.28f, z = -0.12f), scale = Scale(1.0f, 0.95f, 0.72f))
            CubeNode(size = Size(0.22f, 0.13f, 0.045f), materialInstance = accentMaterial, position = Position(y = -0.13f, z = 0.19f))
            CubeNode(size = Size(0.018f, 0.15f, 0.018f), materialInstance = whiteMaterial, position = Position(x = -0.045f, y = 0.18f, z = 0.208f))
            CubeNode(size = Size(0.018f, 0.15f, 0.018f), materialInstance = whiteMaterial, position = Position(x = 0.045f, y = 0.18f, z = 0.208f))
        } else if (look.outfitStyle == 2) {
            CubeNode(size = Size(0.32f, 0.34f, 0.055f), materialInstance = accentMaterial, position = Position(y = 0.02f, z = 0.19f))
            SphereNode(radius = 0.095f, materialInstance = accentMaterial, position = Position(x = -0.20f, y = 0.22f))
            SphereNode(radius = 0.095f, materialInstance = accentMaterial, position = Position(x = 0.20f, y = 0.22f))
            CubeNode(size = Size(0.38f, 0.055f, 0.06f), materialInstance = shoeMaterial, position = Position(y = -0.25f, z = 0.17f))
        } else if (look.outfitStyle == 3) {
            CubeNode(size = Size(0.32f, 0.59f, 0.045f), materialInstance = accentMaterial, position = Position(z = -0.14f, y = -0.02f))
            TorusNode(majorRadius = 0.15f, minorRadius = 0.025f, materialInstance = accentMaterial, position = Position(y = 0.31f))
            SphereNode(radius = 0.04f, materialInstance = whiteMaterial, position = Position(y = -0.13f, z = 0.20f))
        } else {
            CubeNode(size = Size(0.32f, 0.045f, 0.055f), materialInstance = accentMaterial, position = Position(y = -0.23f, z = 0.18f))
            SphereNode(radius = 0.035f, materialInstance = whiteMaterial, position = Position(y = -0.23f, z = 0.23f))
        }
    }

    Node(position = Position(x = -0.235f, y = 1.18f + bounce * 0.35f), rotation = Rotation(z = leftArm)) {
        SphereNode(radius = 0.08f, materialInstance = outfitMaterial)
        CapsuleNode(radius = 0.063f, height = 0.26f, materialInstance = outfitMaterial, position = Position(y = -0.13f))
        CapsuleNode(radius = 0.052f, height = 0.22f, materialInstance = skinMaterial, position = Position(y = -0.34f))
        SphereNode(radius = 0.064f, materialInstance = skinMaterial, position = Position(y = -0.46f))
    }
    Node(position = Position(x = 0.235f, y = 1.18f + bounce * 0.35f), rotation = Rotation(z = rightArm)) {
        SphereNode(radius = 0.08f, materialInstance = outfitMaterial)
        CapsuleNode(radius = 0.063f, height = 0.26f, materialInstance = outfitMaterial, position = Position(y = -0.13f))
        CapsuleNode(radius = 0.052f, height = 0.22f, materialInstance = skinMaterial, position = Position(y = -0.34f))
        SphereNode(radius = 0.064f, materialInstance = skinMaterial, position = Position(y = -0.46f))
    }

    Node(position = Position(y = 1.55f + bounce * 0.5f), rotation = Rotation(z = if (motion == MotionPreset.DANCE) secondaryWave * 8f else 0f)) {
        SphereNode(radius = 0.25f, materialInstance = skinMaterial, scale = faceScale)
        SphereNode(radius = 0.255f, materialInstance = hairMaterial, position = Position(y = 0.115f, z = -0.015f), scale = Scale(1.02f, 0.52f, 1.0f))

        if (look.hairStyle == 1) {
            CapsuleNode(radius = 0.047f, height = 0.18f, materialInstance = hairMaterial, position = Position(x = -0.12f, y = 0.23f), rotation = Rotation(z = -22f))
            CapsuleNode(radius = 0.047f, height = 0.20f, materialInstance = hairMaterial, position = Position(y = 0.25f))
            CapsuleNode(radius = 0.047f, height = 0.18f, materialInstance = hairMaterial, position = Position(x = 0.12f, y = 0.23f), rotation = Rotation(z = 22f))
        } else if (look.hairStyle == 2) {
            CapsuleNode(radius = 0.07f, height = 0.40f, materialInstance = hairMaterial, position = Position(x = -0.21f, y = -0.12f, z = -0.055f))
            CapsuleNode(radius = 0.07f, height = 0.40f, materialInstance = hairMaterial, position = Position(x = 0.21f, y = -0.12f, z = -0.055f))
        } else if (look.hairStyle == 3) {
            SphereNode(radius = 0.105f, materialInstance = hairMaterial, position = Position(x = -0.16f, y = 0.16f))
            SphereNode(radius = 0.105f, materialInstance = hairMaterial, position = Position(x = -0.05f, y = 0.23f))
            SphereNode(radius = 0.105f, materialInstance = hairMaterial, position = Position(x = 0.08f, y = 0.23f))
            SphereNode(radius = 0.105f, materialInstance = hairMaterial, position = Position(x = 0.18f, y = 0.15f))
        }

        SphereNode(radius = 0.052f, materialInstance = whiteMaterial, position = Position(x = -0.085f, y = 0.005f, z = 0.207f))
        SphereNode(radius = 0.052f, materialInstance = whiteMaterial, position = Position(x = 0.085f, y = 0.005f, z = 0.207f))
        SphereNode(radius = 0.026f, materialInstance = eyeMaterial, position = Position(x = -0.085f, y = 0.005f, z = 0.252f))
        SphereNode(radius = 0.026f, materialInstance = eyeMaterial, position = Position(x = 0.085f, y = 0.005f, z = 0.252f))
        CubeNode(size = Size(0.085f, 0.018f, 0.022f), materialInstance = hairMaterial, position = Position(x = -0.085f, y = 0.085f, z = 0.215f), rotation = Rotation(z = 7f))
        CubeNode(size = Size(0.085f, 0.018f, 0.022f), materialInstance = hairMaterial, position = Position(x = 0.085f, y = 0.085f, z = 0.215f), rotation = Rotation(z = -7f))
        SphereNode(radius = 0.033f, materialInstance = skinMaterial, position = Position(y = -0.055f, z = 0.24f))
        CubeNode(size = Size(0.082f, 0.012f, 0.016f), materialInstance = mouthMaterial, position = Position(y = -0.125f, z = 0.219f))

        if (look.beard) {
            SphereNode(radius = 0.13f, materialInstance = hairMaterial, position = Position(y = -0.19f, z = 0.12f), scale = Scale(1.0f, 0.58f, 0.55f))
        }
    }
}