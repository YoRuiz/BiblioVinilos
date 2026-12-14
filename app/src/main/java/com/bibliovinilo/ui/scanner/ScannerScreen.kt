package com.bibliovinilo.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * Escáner de códigos de barras (RF-01): pide el permiso de cámara explicando para qué,
 * ofrece Ajustes y búsqueda manual si se deniega, linterna y vibración al detectar.
 * El código confirmado sale por [onBarcode] (la búsqueda es RF-02).
 */
@Composable
fun ScannerScreen(
    onBarcode: (String) -> Unit,
    onManualSearch: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    var requested by remember { mutableStateOf(context.cameraPermissionRequested()) }
    var canAskAgain by remember { mutableStateOf(context.canAskCameraAgain()) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        requested = true
        context.markCameraPermissionRequested()
        canAskAgain = context.canAskCameraAgain()
    }
    // Al volver de Ajustes puede haber cambiado el permiso.
    LifecycleResumeEffect(Unit) {
        granted = context.hasCameraPermission()
        canAskAgain = context.canAskCameraAgain()
        onPauseOrDispose { }
    }

    val access = when {
        !hasCamera -> CameraAccess.NoCamera
        granted -> null
        requested -> CameraAccess.Denied
        else -> CameraAccess.Rationale
    }
    if (access != null) {
        CameraAccessContent(
            access = access,
            canAskAgain = canAskAgain,
            onAllow = { launcher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = { context.openAppSettings() },
            onManualSearch = onManualSearch,
            onClose = onClose,
        )
        return
    }

    var torchAvailable by remember { mutableStateOf(false) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(BiblioPalette.Ink)) {
        BarcodeCameraPreview(
            torchEnabled = torchOn,
            onTorchAvailable = { torchAvailable = it },
            onBarcode = { code ->
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onBarcode(code)
            },
            modifier = Modifier.fillMaxSize(),
        )
        ScannerOverlay(
            torchAvailable = torchAvailable,
            torchOn = torchOn,
            onToggleTorch = { torchOn = !torchOn },
            onClose = onClose,
        )
    }
}

private const val PREFS = "scanner"
private const val KEY_REQUESTED = "camera_permission_requested"

private fun Context.hasCameraPermission() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** Se recuerda si ya se pidió, para mostrar "denegado" (con Ajustes) y no la explicación inicial. */
private fun Context.cameraPermissionRequested() =
    getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_REQUESTED, false)

private fun Context.markCameraPermissionRequested() =
    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_REQUESTED, true) }

/** Tras dos negativas Android ya no muestra el diálogo: solo queda ir a Ajustes. */
private fun Context.canAskCameraAgain(): Boolean =
    findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
