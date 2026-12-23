package com.example.ui.screens.client

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.FoodAnalysisResult
import com.example.data.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.VitalCard
import com.example.ui.theme.CanvasOffWhite
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestSage
import com.example.ui.theme.LightSageContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TerracottaAlert
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.MemberViewModel
import java.util.concurrent.Executors

@Composable
fun FoodScannerScreen(
    viewModel: MemberViewModel,
    onGoToManualDiary: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val proteinTarget = (profileState as? UiState.Success)?.data?.proteinTargetG?.toInt() ?: 120

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = decodeUriToBitmap(context, uri)
            if (bitmap != null) {
                capturedBitmap = bitmap
                viewModel.analyzeFoodBitmap(bitmap)
            } else {
                cameraError = "Could not load selected image."
            }
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    // If user captured or picked a photo & has result/loading/error, show review panel
    if (capturedBitmap != null || scanState !is UiState.Idle) {
        ScanReviewView(
            bitmap = capturedBitmap,
            scanState = scanState,
            onRetake = {
                capturedBitmap = null
                viewModel.clearScanState()
            },
            onRetry = {
                capturedBitmap?.let { viewModel.analyzeFoodBitmap(it) }
            },
            onManualEntry = {
                capturedBitmap = null
                viewModel.clearScanState()
                onGoToManualDiary()
            },
            onConfirmSave = { name, category, servingLabel, servings, cal, prot, carbs, fat, fiber, confidence, notes, ingredients ->
                viewModel.logMeal(
                    category = category,
                    name = name,
                    servingLabel = servingLabel,
                    servings = servings,
                    calories = cal,
                    proteinG = prot,
                    carbsG = carbs,
                    fatG = fat,
                    fiberG = fiber,
                    source = "AI_SCAN",
                    confidence = confidence,
                    ingredients = ingredients,
                    notes = notes
                )
                capturedBitmap = null
                viewModel.clearScanState()
            }
        )
        return
    }

    // Instant CameraX preview or permission fallback
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasCameraPermission) Color.Black else CanvasOffWhite)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        } catch (e: Exception) {
                            Log.e("FoodScanner", "CameraX bind failed", e)
                            cameraError = "Camera unavailable on this device. Use gallery or manual entry."
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // Top translucent status chip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AI Food Scanner",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "${"%.0f".format(todaySummary.proteinG)}g / ${proteinTarget}g protein today",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                    }
                    StatusPill(
                        label = "Gemini Vision",
                        containerColor = ForestSage.copy(alpha = 0.9f),
                        contentColor = PureWhite
                    )
                }
            }

            // Minimal viewfinder frame
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(250.dp)
                    .border(
                        width = 1.5.dp,
                        color = PureWhite.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(28.dp)
                    )
            )

            // Bottom Snapchat-style capture controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB000000))))
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (cameraError != null) {
                    Text(
                        text = cameraError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                Text(
                    text = "Point at any meal — dal, paneer, roti, eggs, shakes",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.88f)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gallery button (Zero-permission Android Photo Picker)
                    Surface(
                        color = PureWhite.copy(alpha = 0.2f),
                        shape = CircleShape,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.size(52.dp).testTag("gallery_picker_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Pick meal photo from gallery",
                                tint = PureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Shutter Button
                    Surface(
                        color = PureWhite,
                        shape = CircleShape,
                        onClick = {
                            imageCapture.takePicture(
                                cameraExecutor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val bmp = imageProxyToBitmap(image)
                                        image.close()
                                        if (bmp != null) {
                                            capturedBitmap = bmp
                                            viewModel.analyzeFoodBitmap(bmp)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e("FoodScanner", "Capture failed", exception)
                                        cameraError = "Capture failed. Try again or pick from gallery."
                                    }
                                }
                            )
                        },
                        modifier = Modifier
                            .size(76.dp)
                            .border(4.dp, ForestSage, CircleShape)
                            .padding(5.dp)
                            .testTag("capture_food_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Capture food photo",
                                tint = ForestSage,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // Manual entry shortcut
                    Surface(
                        color = PureWhite.copy(alpha = 0.2f),
                        shape = CircleShape,
                        onClick = onGoToManualDiary,
                        modifier = Modifier.size(52.dp).testTag("manual_food_shortcut")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Enter meal manually",
                                tint = PureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Permission prompt / graceful fallback
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_food_bowl),
                        contentDescription = "Balanced Indian high-protein meal bowl",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Snap meals for instant macros",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CharcoalInk
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (permissionDeniedOnce) {
                        "Camera permission is off. You can pick photos from your gallery or search the Indian food database manually."
                    } else {
                        "Allow camera access to open the live AI food scanner immediately, just like a camera app. You can also use gallery or manual entry anytime."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
                Spacer(Modifier.height(18.dp))
                if (!permissionDeniedOnce) {
                    Button(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("allow_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = PureWhite)
                        Spacer(Modifier.width(8.dp))
                        Text("Enable Live Food Camera", color = PureWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_photo_fallback_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ForestSage)
                    Spacer(Modifier.width(8.dp))
                    Text("Scan Photo from Gallery", color = ForestSage)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onGoToManualDiary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("manual_entry_fallback_button")
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, tint = CharcoalInk)
                    Spacer(Modifier.width(8.dp))
                    Text("Search Indian Food Database", color = CharcoalInk)
                }
            }
        }
    }
}

@Composable
private fun ScanReviewView(
    bitmap: Bitmap?,
    scanState: UiState<FoodAnalysisResult>,
    onRetake: () -> Unit,
    onRetry: () -> Unit,
    onManualEntry: () -> Unit,
    onConfirmSave: (
        name: String,
        category: String,
        servingLabel: String,
        servings: Double,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        confidence: String,
        notes: String,
        ingredients: List<String>
    ) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Captured meal photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = PureWhite.copy(alpha = 0.9f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                ) {
                    IconButton(onClick = onRetake) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retake photo", tint = CharcoalInk)
                    }
                }
            }
        }

        when (scanState) {
            is UiState.Loading -> {
                VitalCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = ForestSage)
                        Spacer(Modifier.height(14.dp))
                        Text("Analyzing meal with Gemini Vision...", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Identifying ingredients, portion sizes, and estimated macros.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            }

            is UiState.Error -> {
                VitalCard(containerColor = TerracottaContainer) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = TerracottaAlert)
                            Spacer(Modifier.width(8.dp))
                            Text("Analysis Unavailable", style = MaterialTheme.typography.titleMedium, color = TerracottaAlert)
                        }
                        Text(scanState.message, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                modifier = Modifier.weight(1f)
                            ) { Text("Retry", color = PureWhite) }
                            OutlinedButton(
                                onClick = onManualEntry,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log Manually", color = CharcoalInk) }
                        }
                    }
                }
            }

            is UiState.Success -> {
                val res = scanState.data
                var name by remember(res) { mutableStateOf(res.foodName) }
                var category by remember(res) { mutableStateOf(res.category) }
                var multiplier by remember(res) { mutableDoubleStateOf(1.0) }
                var calText by remember(res) { mutableStateOf(res.calories.toString()) }
                var protText by remember(res) { mutableStateOf("%.1f".format(res.proteinG)) }
                var carbsText by remember(res) { mutableStateOf("%.1f".format(res.carbsG)) }
                var fatText by remember(res) { mutableStateOf("%.1f".format(res.fatG)) }

                VitalCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ForestSage, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Estimate (${res.modelUsed})", style = MaterialTheme.typography.labelMedium, color = ForestSage)
                            }
                            StatusPill(
                                label = "${res.confidence} confidence",
                                containerColor = if (res.confidence == "HIGH") LightSageContainer else WarmAmberContainer,
                                contentColor = if (res.confidence == "HIGH") ForestSage else WarmAmber
                            )
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Dish / Food Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Portion Adjustment (${"%.1f".format(multiplier)}x · ${res.servingLabel})", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5, 1.0, 1.5, 2.0).forEach { factor ->
                                FilterChip(
                                    selected = multiplier == factor,
                                    onClick = {
                                        multiplier = factor
                                        calText = (res.calories * factor).toInt().toString()
                                        protText = "%.1f".format(res.proteinG * factor)
                                        carbsText = "%.1f".format(res.carbsG * factor)
                                        fatText = "%.1f".format(res.fatG * factor)
                                    },
                                    label = { Text("${factor}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LightSageContainer,
                                        selectedLabelColor = ForestSage
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = protText,
                                onValueChange = { protText = it },
                                label = { Text("Protein (g)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = calText,
                                onValueChange = { calText = it },
                                label = { Text("Calories") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = carbsText,
                                onValueChange = { carbsText = it },
                                label = { Text("Carbs (g)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fatText,
                                onValueChange = { fatText = it },
                                label = { Text("Fat (g)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Save to Meal Category", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("BREAKFAST" to "Brkfst", "LUNCH" to "Lunch", "DINNER" to "Dinner", "SNACK" to "Snack").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = category == k,
                                    onClick = { category = k },
                                    label = { Text(lbl) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestSage,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        AnimatedVisibility(visible = res.ingredients.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Estimated Ingredients", style = MaterialTheme.typography.titleSmall)
                                res.ingredients.forEach { ing ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${ing.name} (${ing.portion})", style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                                        Text("${"%.1f".format(ing.proteinG)}g P · ${ing.calories} kcal", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Note: ${res.notes} AI values are visual estimates, not lab measurements.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onRetake,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Text("Retake", color = CharcoalInk)
                            }
                            Button(
                                onClick = {
                                    onConfirmSave(
                                        name.ifBlank { res.foodName },
                                        category,
                                        res.servingLabel,
                                        res.servings * multiplier,
                                        calText.toIntOrNull() ?: res.calories,
                                        protText.toDoubleOrNull() ?: res.proteinG,
                                        carbsText.toDoubleOrNull() ?: res.carbsG,
                                        fatText.toDoubleOrNull() ?: res.fatG,
                                        res.fiberG * multiplier,
                                        res.confidence,
                                        res.notes,
                                        res.ingredients.map { "${it.name} (${it.portion})" }
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                modifier = Modifier.weight(1.4f).height(50.dp).testTag("confirm_save_scan_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Meal", color = PureWhite, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
    return try {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val rotation = imageProxy.imageInfo.rotationDegrees
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } else {
            raw
        }
    } catch (e: Exception) {
        Log.e("FoodScanner", "Bitmap decode failed", e)
        null
    }
}

private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
    } catch (e: Exception) {
        Log.e("FoodScanner", "Gallery decode failed", e)
        null
    }
}
