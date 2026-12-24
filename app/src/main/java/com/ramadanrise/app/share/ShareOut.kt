package com.ramadanrise.app.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.ramadanrise.app.BuildConfig
import java.io.File

/** Where a share image can go. */
enum class ShareTarget { INSTAGRAM, WHATSAPP, SAVE, MORE }

/** Sends share images to Instagram stories, WhatsApp, the gallery or the system share sheet. */
object ShareOut {
    const val INSTAGRAM = "com.instagram.android"
    private val WHATSAPP = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun installed(ctx: Context, pkg: String): Boolean = try {
        ctx.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun targets(ctx: Context): List<ShareTarget> = buildList {
        if (installed(ctx, INSTAGRAM)) add(ShareTarget.INSTAGRAM)
        if (WHATSAPP.any { installed(ctx, it) }) add(ShareTarget.WHATSAPP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(ShareTarget.SAVE)
        add(ShareTarget.MORE)
    }

    private fun file(ctx: Context, bmp: Bitmap, name: String): Uri {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "$name.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".share", f)
    }

    /** Returns false when the target app could not be opened (the caller then shows a message). */
    fun send(ctx: Context, target: ShareTarget, bmp: Bitmap, name: String, message: String): Boolean {
        val text = "$message\n${ShareCards.STORE_URL}"
        return when (target) {
            ShareTarget.SAVE -> save(ctx, bmp, name)
            ShareTarget.MORE -> {
                ShareCards.share(ctx, bmp, name, message)
                true
            }
            ShareTarget.INSTAGRAM -> {
                val uri = file(ctx, bmp, name)
                ctx.grantUriPermission(INSTAGRAM, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // Meta's story intent needs a Facebook App ID; without one, Instagram's own share screen offers Story.
                val story = BuildConfig.FACEBOOK_APP_ID.takeIf { it.isNotEmpty() }?.let { id ->
                    Intent("com.instagram.share.ADD_TO_STORY")
                        .setDataAndType(uri, "image/png")
                        .putExtra("source_application", id)
                        .setPackage(INSTAGRAM)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                (story != null && start(ctx, story)) || start(ctx, stream(uri, text).setPackage(INSTAGRAM))
            }
            ShareTarget.WHATSAPP -> {
                val uri = file(ctx, bmp, name)
                WHATSAPP.filter { installed(ctx, it) }.any { pkg ->
                    ctx.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    start(ctx, stream(uri, text).setPackage(pkg))
                }
            }
        }
    }

    private fun stream(uri: Uri, text: String) = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        .also { it.clipData = ClipData.newRawUri(null, uri) }

    private fun start(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** Saves to Pictures/Ramadan Rise. Android 10+ needs no storage permission for this. */
    fun save(ctx: Context, bmp: Bitmap, name: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name-${System.currentTimeMillis() / 1000}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ramadan Rise")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }
}
