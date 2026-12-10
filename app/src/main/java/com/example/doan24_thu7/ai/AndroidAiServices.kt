package com.example.doan24_thu7.ai

import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object AndroidAiServices {
    fun cameraUri(context: Context): Uri {
        val dir=File(context.cacheDir,"camera").apply { mkdirs() }
        return FileProvider.getUriForFile(context,"${context.packageName}.files",File.createTempFile("receipt-",".jpg",dir))
    }
    fun decodeImage(context: Context, uri: Uri): Bitmap {
        val resolver=context.contentResolver
        val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it,null,bounds) }
        require(bounds.outWidth>0 && bounds.outHeight>0) { "Không đọc được ảnh. Chọn ảnh JPEG hoặc PNG rõ nét." }
        require(bounds.outWidth.toLong()*bounds.outHeight<=100_000_000L) { "Ảnh quá lớn. Hãy cắt phần chứng từ cần quét." }
        var sample=1
        while(maxOf(bounds.outWidth,bounds.outHeight)/sample>2400) sample*=2
        val bitmap=resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=sample })
        } ?: error("Không thể mở ảnh")
        val orientation=runCatching { resolver.openInputStream(uri).use { ExifInterface(it!!).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL) } }.getOrDefault(1)
        val matrix=Matrix()
        when(orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f,1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f,-1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f);matrix.postScale(-1f,1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f);matrix.postScale(-1f,1f) }
        }
        if(matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true).also { if(it!=bitmap) bitmap.recycle() }
    }
    suspend fun recognize(context: Context, uri: Uri): String = OcrWork.gate.run { withContext(Dispatchers.IO) {
        val bitmap=decodeImage(context,uri)
        val recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        // Cleanup on task completion, including cancellation, avoids recycling an image still in native OCR.
        withContext(NonCancellable) { suspendCancellableCoroutine { continuation ->
            recognizer.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener { result -> if(continuation.isActive) {
                    // ML Kit can return table columns as separate text blocks. Rejoin by baseline.
                    val cells=result.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                        line.boundingBox?.let { box -> OcrCell(line.text,box.left.toFloat(),box.exactCenterY(),box.height().toFloat()) }
                    }
                    continuation.resume(OcrLayout.text(cells).ifBlank { result.text })
                } }
                .addOnFailureListener { error -> if(continuation.isActive) continuation.resumeWithException(error) }
                .addOnCompleteListener { recognizer.close();bitmap.recycle() }
        }
    }
    }}
    suspend fun recognizeCloud(context: Context, uri: Uri, endpoint: String, token: String): String = OcrWork.gate.run { withContext(Dispatchers.IO) {
        val url=URL(endpoint.trim().trimEnd('/')+"/v1/ocr")
        require(url.protocol=="https" && url.userInfo==null && url.query==null && url.ref==null) { "Máy chủ OCR phải dùng HTTPS, không kèm thông tin đăng nhập trong URL." }
        require(token.length>=24) { "Token truy cập phải có ít nhất 24 ký tự." }
        val bitmap=decodeImage(context,uri)
        val bytes=java.io.ByteArrayOutputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG,92,out);bitmap.recycle();out.toByteArray() }
        val connection=(url.openConnection() as HttpsURLConnection).apply {
            requestMethod="POST";connectTimeout=15_000;readTimeout=45_000;doOutput=true;instanceFollowRedirects=false
            setRequestProperty("Authorization","Bearer $token");setRequestProperty("Content-Type","image/jpeg")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            if(connection.responseCode!=200) {
                val retry=connection.getHeaderField("Retry-After")?.toIntOrNull()?.coerceIn(1,300)
                error(if(connection.responseCode in listOf(429,503,504)) "Máy chủ đang bận hoặc tạm ngừng. Thử lại sau ${retry ?: 30} giây."
                    else "OCR máy chủ trả lỗi ${connection.responseCode}.")
            }
            val body=connection.inputStream.bufferedReader().use { reader ->
                val buffer=CharArray(256_001);var count=0
                while(count<buffer.size) { val n=reader.read(buffer,count,buffer.size-count);if(n<0) break;count+=n }
                require(count<buffer.size) { "Kết quả OCR quá lớn" };String(buffer,0,count)
            }
            JSONObject(body).getString("text")
        } finally { connection.disconnect() }
    }
    }
    fun qrBitmap(payload: String, size: Int=720): Bitmap {
        val bits=QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,size,size,
            mapOf(EncodeHintType.MARGIN to 4,EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
        return Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888).apply {
            val pixels=IntArray(size*size) { i -> if(bits[i%size,i/size]) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
            setPixels(pixels,0,size,0,0,size,size)
        }
    }
    fun share(context: Context, text: String, bitmap: Bitmap? = null) {
        val intent=Intent(Intent.ACTION_SEND).apply {
            type=if(bitmap==null) "text/plain" else "image/png"
            putExtra(Intent.EXTRA_TEXT,text)
            if(bitmap!=null) {
                val directory=File(context.cacheDir,"shared").apply { mkdirs() }
                val file=File.createTempFile("vietqr-",".png",directory)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
                val uri=FileProvider.getUriForFile(context,"${context.packageName}.files",file)
                putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newUri(context.contentResolver,"VietQR",uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent,"Chia sẻ bản nháp nhắc nợ"))
    }
}
