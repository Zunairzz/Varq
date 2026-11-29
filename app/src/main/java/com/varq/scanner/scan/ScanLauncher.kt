package com.varq.scanner.scan

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.varq.scanner.R

/**
 * Opens Google's on-device document scanner (edge finding, auto capture, crop,
 * filters and mark removal) and returns the page images.
 *
 * @param pageLimit 0 for any number of pages, 2 for an ID card.
 */
@Composable
fun rememberScanner(pageLimit: Int = 0, onPages: (List<Uri>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages.orEmpty()
            val uris = pages.map { it.imageUri }
            if (uris.isNotEmpty()) onPages(uris)
        }
    }
    return remember(pageLimit) {
        {
            val builder = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            if (pageLimit > 0) builder.setPageLimit(pageLimit)
            val activity = context.findActivity()
            if (activity == null) {
                Toast.makeText(context, R.string.scan_failed, Toast.LENGTH_LONG).show()
            } else {
                GmsDocumentScanning.getClient(builder.build())
                    .getStartScanIntent(activity)
                    .addOnSuccessListener { sender -> launcher.launch(IntentSenderRequest.Builder(sender).build()) }
                    .addOnFailureListener { Toast.makeText(context, R.string.scan_failed, Toast.LENGTH_LONG).show() }
            }
        }
    }
}

/** Opens the photo picker (no storage permission needed) for one or more images. */
@Composable
fun rememberPhotoPicker(onPicked: (List<Uri>) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { uris ->
        if (uris.isNotEmpty()) onPicked(uris)
    }
    return remember {
        { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
