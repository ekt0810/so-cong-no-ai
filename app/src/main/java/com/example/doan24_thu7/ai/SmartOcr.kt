package com.example.doan24_thu7.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.*
import java.security.MessageDigest

enum class OcrMode { AUTO, DOCUMENT, HANDWRITING, FAST, CLOUD }
data class SmartOcrResult(val text: String, val source: String, val diagnostic: String,
    val warnings: List<String> = emptyList(), val cached: Boolean = false, val alternativeText:String = "")

/** Bounded, session-only content cache; never persists document text or cloud credentials. */
object SmartOcr {
    private data class Entry(val result:SmartOcrResult,val at:Long)
    private val cache=LinkedHashMap<String,Entry>(4,.75f,true)
    fun clearCache() = synchronized(cache) { cache.clear() }
    private fun score(text:String):Int {
        val d=InvoiceParser.parse(text)
        return (if(d.total!=null) 4 else 0)+(if(d.phone.isNotBlank()) 2 else 0)+
            (if(d.dueDate.isNotBlank()) 2 else 0)+(if(d.prepaid!=null) 1 else 0)+
            (if(d.items.size>1) 2 else 0)
    }
    private fun allowHeavy(context:Context):Boolean {
        val manager=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info=ActivityManager.MemoryInfo();manager.getMemoryInfo(info)
        return !info.lowMemory && info.availMem>350L*1024*1024
    }
    suspend fun recognize(context:Context,uri:Uri,mode:OcrMode,endpoint:String,token:String,
                          status:(String)->Unit):SmartOcrResult {
        val key=withContext(Dispatchers.IO) {
            val digest=MessageDigest.getInstance("SHA-256");var count=0L
            requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                val buffer=ByteArray(16_384)
                while(true) {
                    currentCoroutineContext().ensureActive()
                    val n=input.read(buffer);if(n<0) break
                    count+=n;require(count<=20L*1024*1024) { "Ảnh vượt 20 MB. Hãy cắt hoặc giảm kích thước ảnh." }
                    digest.update(buffer,0,n)
                }
            }
            mode.name+":"+digest.digest().joinToString("") { "%02x".format(it) }
        }
        if(mode!=OcrMode.CLOUD) synchronized(cache) {
            cache[key]?.takeIf { System.nanoTime()-it.at < 300_000_000_000L }?.let { return it.result.copy(cached=true) }
        }
        val started=System.nanoTime()
        val heavy=allowHeavy(context)
        val result=withTimeout(120_000) {
            when(mode) {
                OcrMode.CLOUD -> {
                    status("Đang nhận diện qua máy chủ đã xác nhận…")
                    try { SmartOcrResult(AndroidAiServices.recognizeCloud(context,uri,endpoint,token),"Cloud Vision","") }
                    catch(e:CancellationException) { throw e }
                    catch(e:Exception) {
                        status("Máy chủ chưa sẵn sàng; chuyển sang chữ in trên thiết bị…")
                        SmartOcrResult(AndroidAiServices.recognize(context,uri),"ML Kit · dự phòng trên thiết bị","",
                            listOf("${e.message.orEmpty().take(200)} Đã thử OCR chữ in offline; nếu là chữ viết tay, chọn chế độ Viết tay để đọc lại."))
                    }
                }
                OcrMode.HANDWRITING, OcrMode.DOCUMENT -> {
                    require(heavy) { "Bộ nhớ đang thấp. Đóng ứng dụng khác hoặc dùng Chữ in nhanh trước khi thử mô hình nặng." }
                    status(if(mode==OcrMode.HANDWRITING) "Đang đọc từng dòng chữ viết tay…" else "Đang phân tích bố cục hóa đơn…")
                    val r=if(mode==OcrMode.HANDWRITING) VietnameseHandwritingOcr.recognize(context,uri) else OfflineDocumentOcr.recognize(context,uri)
                    SmartOcrResult(r.text,if(mode==OcrMode.HANDWRITING) "VietOCR tiếng Việt · trên thiết bị" else "PP-OCRv6 · trên thiết bị",
                        "${r.lineCount} vùng chữ · ${r.lowConfidenceCount} vùng cần kiểm tra kỹ")
                }
                OcrMode.FAST -> { status("Đang đọc chữ in nhanh…");SmartOcrResult(AndroidAiServices.recognize(context,uri),"ML Kit · trên thiết bị","") }
                OcrMode.AUTO -> {
                    status("Bước 1/2: đọc nhanh và kiểm tra trường dữ liệu…")
                    val fast=AndroidAiServices.recognize(context,uri)
                    if((score(fast)>=9 && InvoiceParser.parse(fast).unresolvedLines.isEmpty()) || !heavy) SmartOcrResult(fast,"Tự động · ML Kit", "",
                        if(!heavy) listOf("Bộ nhớ thấp: đã chọn mô hình nhẹ. Có thể quét lại Hóa đơn khi máy có đủ bộ nhớ.") else emptyList())
                    else {
                        status("Bước 2/2: thiếu trường rõ ràng, phân tích lại bố cục hóa đơn…")
                        val full=try { OfflineDocumentOcr.recognize(context,uri) }
                            catch(e:CancellationException) { throw e }
                            catch(e:Exception) {
                                return@withTimeout SmartOcrResult(fast,"Tự động · giữ kết quả ML Kit","",
                                    listOf("Bộ phân tích bố cục chưa hoàn tất. Giữ kết quả đọc nhanh để bạn kiểm tra hoặc quét lại."))
                            }
                        val fastDraft=InvoiceParser.parse(fast);val fullDraft=InvoiceParser.parse(full.text)
                        val conflict=fastDraft.total!=null && fullDraft.total!=null && fastDraft.total!=fullDraft.total
                        val chosen=if(score(full.text)>=score(fast)) full.text else fast
                        SmartOcrResult(chosen,"Tự động · đối chiếu ML Kit / PP-OCRv6", "Đã kiểm tra bằng 2 bộ nhận diện",
                            buildList {
                                if(conflict) add("Hai bộ OCR đọc TỔNG TIỀN khác nhau: ${fastDraft.total} / ${fullDraft.total} đ. Bắt buộc đối chiếu ảnh và sửa đúng số tiền.")
                                if(score(chosen)<7) add("Chứng từ chưa đủ trường rõ ràng. Nếu là chữ viết tay, chọn Viết tay tiếng Việt; không dùng kết quả như dữ liệu đã xác minh.")
                            },alternativeText=if(chosen==fast) full.text else fast)
                    }
                }
            }
        }
        currentCoroutineContext().ensureActive()
        val complete=result.copy(diagnostic=listOf(result.diagnostic,"${(System.nanoTime()-started)/1_000_000} ms").filter { it.isNotBlank() }.joinToString(" · "))
        if(mode!=OcrMode.CLOUD) synchronized(cache) {
            cache[key]=Entry(complete,System.nanoTime());while(cache.size>4) cache.remove(cache.keys.first())
        }
        return complete
    }
}
