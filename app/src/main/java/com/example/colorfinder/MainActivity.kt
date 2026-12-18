package com.example.colorfinder

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                ColorFinderApp()
            }
        }
    }
}

@Composable
fun ColorFinderApp() {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    if (hasPermission) {
        ColorScreen()
    } else {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Text(
                "Нужен доступ к камере, чтобы определять цвет",
                color = Color.White,
                modifier = Modifier.padding(32.dp).clickable { launcher.launch(Manifest.permission.CAMERA) }
            )
        }
    }
}

@Composable
fun ColorScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var argb by remember { mutableIntStateOf(0xFF808080.toInt()) }
    var frozen by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    val frozenFlag = remember { AtomicBoolean(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    val rgb = argb and 0xFFFFFF
    val r = (rgb shr 16) and 0xFF
    val g = (rgb shr 8) and 0xFF
    val b = rgb and 0xFF
    val hex = "#%02X%02X%02X".format(r, g, b)
    val name = remember(rgb) { ColorNames.nameFor(rgb) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                    analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { image ->
                        try {
                            if (!frozenFlag.get()) {
                                val plane = image.planes[0]
                                val buf = plane.buffer
                                val rowStride = plane.rowStride
                                val pixelStride = plane.pixelStride
                                val cx = image.width / 2
                                val cy = image.height / 2
                                val radius = 6
                                var sr = 0L; var sg = 0L; var sb = 0L; var n = 0
                                for (y in (cy - radius)..(cy + radius)) {
                                    for (x in (cx - radius)..(cx + radius)) {
                                        val idx = y * rowStride + x * pixelStride
                                        sr += buf.get(idx).toInt() and 0xFF
                                        sg += buf.get(idx + 1).toInt() and 0xFF
                                        sb += buf.get(idx + 2).toInt() and 0xFF
                                        n++
                                    }
                                }
                                val color = (0xFF shl 24) or
                                    ((sr / n).toInt() shl 16) or
                                    ((sg / n).toInt() shl 8) or
                                    (sb / n).toInt()
                                argb = color
                            }
                        } finally {
                            image.close()
                        }
                    }
                    provider.unbindAll()
                    camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        // Прицел в центре
        Canvas(Modifier.align(Alignment.Center).size(80.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(Color(0x99000000), radius = size.minDimension / 2, style = Stroke(width = 9f))
            drawCircle(Color.White, radius = size.minDimension / 2 - 2f, style = Stroke(width = 5f))
            drawCircle(Color.White, radius = 5f, center = c)
        }

        // Нижняя панель
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xCC4A4440))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(argb))
                        .border(2.dp, Color(0xAAFFFFFF), RoundedCornerShape(20.dp))
                )
                Column {
                    Text(name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(hex, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                    Text("R $r   G $g   B $b", color = Color(0xB3FFFFFF), fontSize = 16.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PanelButton(
                    icon = if (frozen) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    label = if (frozen) "Старт" else "Стоп",
                    modifier = Modifier.weight(1f)
                ) {
                    frozen = !frozen
                    frozenFlag.set(frozen)
                }
                PanelButton(
                    icon = Icons.Filled.ContentCopy,
                    label = "Копировать",
                    modifier = Modifier.weight(1f)
                ) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("color", hex))
                    Toast.makeText(context, "Скопировано: $hex", Toast.LENGTH_SHORT).show()
                }
                PanelButton(
                    icon = if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    label = "Фонарик",
                    modifier = Modifier.weight(1f)
                ) {
                    val cam = camera
                    if (cam != null && cam.cameraInfo.hasFlashUnit()) {
                        torchOn = !torchOn
                        cam.cameraControl.enableTorch(torchOn)
                    } else {
                        Toast.makeText(context, "Фонарик недоступен", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x33FFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp))
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
