@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class
)
package com.example.gym.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerMode
import platform.UIKit.UIViewController
import platform.Foundation.NSURL
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.writeToURL
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.create
import platform.darwin.NSObject

private fun getRootViewController(): UIViewController? {
    val keyWindow = UIApplication.sharedApplication.windows
        .mapNotNull { it as? platform.UIKit.UIWindow }
        .firstOrNull { it.isKeyWindow() }
    return keyWindow?.rootViewController
        ?: UIApplication.sharedApplication.keyWindow?.rootViewController
        ?: UIApplication.sharedApplication.windows.firstOrNull()?.let { (it as? platform.UIKit.UIWindow)?.rootViewController }
}

private class DocumentPickerDelegate(
    private val onFilePicked: (String?) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        if (url != null) {
            val isAccessing = url.startAccessingSecurityScopedResource()
            try {
                val content = NSString.stringWithContentsOfURL(url, NSUTF8StringEncoding, null)
                onFilePicked(content)
            } catch (e: Exception) {
                onFilePicked(null)
            } finally {
                if (isAccessing) {
                    url.stopAccessingSecurityScopedResource()
                }
            }
        } else {
            onFilePicked(null)
        }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onFilePicked(null)
    }
}

private class DocumentSaverDelegate(
    private val onResult: (Boolean) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        onResult(true)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onResult(false)
    }
}

@Composable
actual fun rememberFilePickerLauncher(
    onFilePicked: (String?) -> Unit
): () -> Unit {
    val delegate = remember { DocumentPickerDelegate(onFilePicked) }
    return {
        val rootVC = getRootViewController()
        if (rootVC != null) {
            val picker = UIDocumentPickerViewController(
                documentTypes = listOf("public.json"),
                inMode = UIDocumentPickerMode.UIDocumentPickerModeImport
            )
            picker.delegate = delegate
            rootVC.presentViewController(picker, animated = true, completion = null)
        } else {
            onFilePicked(null)
        }
    }
}

@Composable
actual fun rememberFileSaverLauncher(
    fileName: String,
    content: String,
    onResult: (Boolean) -> Unit
): () -> Unit {
    val delegate = remember { DocumentSaverDelegate(onResult) }
    return {
        val rootVC = getRootViewController()
        if (rootVC != null) {
            val tempDir = NSTemporaryDirectory()
            val tempFilePath = tempDir + fileName
            val tempUrl = NSURL.fileURLWithPath(tempFilePath)
            
            val nsString = NSString.create(string = content)
            val writeSuccess = nsString.writeToURL(tempUrl, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            
            if (writeSuccess) {
                val picker = UIDocumentPickerViewController(
                    uRLs = listOf(tempUrl),
                    inMode = UIDocumentPickerMode.UIDocumentPickerModeExportToService
                )
                picker.delegate = delegate
                rootVC.presentViewController(picker, animated = true, completion = null)
            } else {
                onResult(false)
            }
        } else {
            onResult(false)
        }
    }
}

