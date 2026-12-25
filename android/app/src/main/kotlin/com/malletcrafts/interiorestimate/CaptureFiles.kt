package com.malletcrafts.interiorestimate

import android.content.Context
import android.provider.MediaStore
import java.io.File

/**
 * What this phone keeps of the capture [id] beside its row goes: its marks and figures (Face Prep's and survey prep's), the
 * original picture [pano], and its faces in the gallery. AFTER THE ROW (CaptureStore.delete): files first would leave a row
 * pointing at nothing if the delete were interrupted; the row first leaves files that cost disk and nothing else.
 */
internal fun deleteCaptureFiles(context: Context, id: String, pano: String) {
    FacePrepStore(context).delete(id)
    SurveyPrepStore(context).delete(id)
    runCatching { File(pano).delete() }
    runCatching {
        context.contentResolver.delete(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?", // text:value SQL, never shown
            arrayOf("$id%"))
    }
}
