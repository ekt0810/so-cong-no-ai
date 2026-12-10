package com.example.doan24_thu7.ai

import android.content.Context
import android.net.Uri
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class DocumentOcrResult(val text: String,val lineCount: Int,val lowConfidenceCount: Int,val elapsedMs: Long)

/** Bundled PP-OCRv6 small det + rec; no server, token or downloaded-at-runtime weights. */
object OfflineDocumentOcr {
    
    suspend fun recognize(context: Context,uri: Uri): DocumentOcrResult = OcrWork.gate.run {
        withContext(Dispatchers.IO) {
            check(OpenCVUtils.init(context)) { "Không khởi tạo được bộ xử lý ảnh trên thiết bị này." }
            val bitmap=AndroidAiServices.decodeImage(context,uri)
            var engine: PaddleOCR?=null
            try {
                withContext(NonCancellable) { engine=PaddleOCR.create(context,
                    PaddleOCRConfig(detLimitSideLen=960,detLimitType="max",detMaxSideLimit=1600,
                        detBoxThresh=.5f,recScoreThresh=.3f,recBatchSize=1),
                    EngineConfig(numThreads=2)) }
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val result=engine!!.recognize(bitmap)
                // Rejoin cells on the same baseline; keep table delimiters so qty/price can be parsed.
                data class Cell(val text:String,val x:Float,val y:Float,val height:Float)
                val cells=result.results.filter { it.text.isNotBlank() }.map { item ->
                    val points=item.box.points
                    Cell(item.text,points.minOf { it.x },points.map { it.y }.average().toFloat(),
                        (points.maxOf { it.y }-points.minOf { it.y }).coerceAtLeast(1f))
                }.sortedBy { it.y }
                val rows=mutableListOf<MutableList<Cell>>()
                cells.forEach { c ->
                    val row=rows.lastOrNull()
                    if(row!=null && abs(row.map { it.y }.average()-c.y)<minOf(row.maxOf { it.height },c.height)*.55)
                        row.add(c) else rows.add(mutableListOf(c))
                }
                val text=rows.joinToString("\n") { row ->
                    val sorted=row.sortedBy { it.x }
                    val first=normalizeText(sorted.first().text)
                    val label=Regex("^(khach|ten khach|ho ten|dia chi|cong ty|ma so thue|mst|email|sdt|dien thoai|tong|da tra|tra truoc|han|hen|ngay)").containsMatchIn(first)
                    sorted.joinToString(if(label) " " else " | ") { it.text }
                }
                DocumentOcrResult(text,result.results.size,result.results.count { it.confidence<.8f },result.totalTimeMs)
            } finally {
                withContext(NonCancellable) { engine?.release() }
                bitmap.recycle()
            }
        }
    }
}
