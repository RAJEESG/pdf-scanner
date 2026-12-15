package com.example.pdfscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream

data class EditablePdfPage(
    val id: Long,
    val bitmap: Bitmap,
    val rotationDegrees: Int = 0
)

@Composable
fun PdfReaderEditorScreen() {
    val context = LocalContext.current
    val pages = remember { mutableStateListOf<EditablePdfPage>() }
    var documentName by remember { mutableStateOf("Edited_PDF") }
    var nextPageId by remember { mutableStateOf(1L) }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val loaded = renderPdfPages(context, uri, startId = 1L)
            pages.clear()
            pages.addAll(loaded)
            nextPageId = (loaded.maxOfOrNull { it.id } ?: 0L) + 1L
            documentName = "Edited_${System.currentTimeMillis() / 1000}"
        }
    }

    val mergePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val loaded = renderPdfPages(context, uri, startId = nextPageId)
            pages.addAll(loaded)
            nextPageId += loaded.size
            Toast.makeText(context, "Added ${loaded.size} page(s)", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open PDF")
            }

            OutlinedButton(
                onClick = { mergePdfLauncher.launch(arrayOf("application/pdf")) },
                enabled = pages.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Merge PDF")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pages.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Open any PDF to read, rotate, reorder, delete, or merge pages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            OutlinedTextField(
                value = documentName,
                onValueChange = { documentName = it },
                label = { Text("Output PDF Name") },
                singleLine = true,
                suffix = { Text(".pdf") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val uri = exportPagesToPdfUri(context, pages)
                        if (uri != null) savePdfToDownloads(context, uri, documentName)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }

                Button(
                    onClick = {
                        val uri = exportPagesToPdfUri(context, pages)
                        if (uri != null) sharePdfToWhatsApp(context, uri, documentName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(pages, key = { _, item -> item.id }) { index, page ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Page ${index + 1} of ${pages.size}",
                                    fontWeight = FontWeight.SemiBold
                                )

                                Row {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val item = pages.removeAt(index)
                                                pages.add(index - 1, item)
                                            }
                                        },
                                        enabled = index > 0
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up")
                                    }

                                    IconButton(
                                        onClick = {
                                            if (index < pages.size - 1) {
                                                val item = pages.removeAt(index)
                                                pages.add(index + 1, item)
                                            }
                                        },
                                        enabled = index < pages.size - 1
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down")
                                    }

                                    IconButton(
                                        onClick = {
                                            pages[index] = page.copy(
                                                rotationDegrees = (page.rotationDegrees + 90) % 360
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate")
                                    }

                                    IconButton(
                                        onClick = { pages.removeAt(index) }
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            val displayBitmap = remember(page.bitmap, page.rotationDegrees) {
                                rotateBitmap(page.bitmap, page.rotationDegrees)
                            }

                            Image(
                                bitmap = displayBitmap.asImageBitmap(),
                                contentDescription = "Page ${index + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun renderPdfPages(context: Context, uri: Uri, startId: Long): List<EditablePdfPage> {
    val result = mutableListOf<EditablePdfPage>()
    try {
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val bitmap = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(EditablePdfPage(id = startId + i, bitmap = bitmap))
                    }
                }
            }
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
    return result
}

private fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
    if (degrees == 0) return source
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun exportPagesToPdfUri(context: Context, pages: List<EditablePdfPage>): Uri? {
    return try {
        val pdfDocument = PdfDocument()
        pages.forEachIndexed { index, page ->
            val bmp = rotateBitmap(page.bitmap, page.rotationDegrees)
            val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, index + 1).create()
            val pdfPage = pdfDocument.startPage(pageInfo)
            pdfPage.canvas.drawBitmap(bmp, 0f, 0f, null)
            pdfDocument.finishPage(pdfPage)
        }
        val outFile = File(context.cacheDir, "edited_export.pdf")
        FileOutputStream(outFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        Uri.fromFile(outFile)
    } catch (e: Exception) {
        Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        null
    }
}
