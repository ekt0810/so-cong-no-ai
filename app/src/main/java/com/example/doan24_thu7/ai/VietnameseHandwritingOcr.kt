package com.example.doan24_thu7.ai

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/** Vietnamese handwriting: PP-OCR detection + fine-tuned VietOCR Transformer recognition.
 * Model attribution and pinned SHA256: assets/models/vietocr/MODEL_MANIFEST.json.
 * No network requests. Never correct amounts using a language model or customer database.
 */
object VietnameseHandwritingOcr {
    
    suspend fun recognize(context:Context,uri:Uri):DocumentOcrResult=OcrWork.gate.run {
        withContext(Dispatchers.IO) {
            val start=System.currentTimeMillis()
            val image=AndroidAiServices.decodeImage(context,uri)
            try {
                val regions=if(image.width>image.height*3) listOf(Rect(0,0,image.width,image.height))
                    else detectRows(context,image)
                require(regions.size<=60) { "Chứng từ quá nhiều dòng. Hãy cắt thành từng phần dưới 60 dòng." }
                val lines=mutableListOf<Pair<String,Double>>()
                LineRecognizer(context).use { recognizer ->
                    for(region in regions) {
                        currentCoroutineContext().ensureActive()
                        val crop=Bitmap.createBitmap(image,region.left,region.top,region.width(),region.height())
                        try { lines+=recognizer.read(crop) }
                        finally { if(crop!==image) crop.recycle() }
                    }
                }
                DocumentOcrResult(lines.joinToString("\n") { it.first },lines.size,
                    lines.count { it.second<.8 },System.currentTimeMillis()-start)
            } finally { image.recycle() }
        }
    }

    private suspend fun detectRows(context:Context,image:Bitmap):List<Rect> {
        check(OpenCVUtils.init(context))
        var detector:PaddleOCR?=null
        withContext(NonCancellable) { detector=PaddleOCR.create(context,
            PaddleOCRConfig(detLimitSideLen=1280,detLimitType="max",detBoxThresh=.45f,
                detUnclipRatio=2f,recScoreThresh=0f,recBatchSize=1),EngineConfig(numThreads=2)) }
        val boxes=try {
            currentCoroutineContext().ensureActive()
            detector!!.recognize(image).results.map { item ->
            val p=item.box.points
            Rect(p.minOf { it.x }.toInt().coerceAtLeast(0),p.minOf { it.y }.toInt().coerceAtLeast(0),
                p.maxOf { it.x }.toInt().coerceAtMost(image.width),p.maxOf { it.y }.toInt().coerceAtMost(image.height))
        }.filter { it.width()>0 && it.height()>0 }.sortedBy { it.centerY() } }
        finally { withContext(NonCancellable) { detector?.release() } }
        val rows=mutableListOf<Rect>()
        for(box in boxes) {
            val last=rows.lastOrNull()
            if(last!=null && abs(last.centerY()-box.centerY())<minOf(last.height(),box.height())*.6f) last.union(box)
            else rows.add(Rect(box))
        }
        return rows.map {
            val padding=maxOf(2,(it.height()*.08).toInt())
            Rect((it.left-padding).coerceAtLeast(0),(it.top-padding).coerceAtLeast(0),
                (it.right+padding).coerceAtMost(image.width),(it.bottom+padding).coerceAtMost(image.height))
        }
    }

    private class LineRecognizer(context:Context):java.io.Closeable {
        private val env=OrtEnvironment.getEnvironment()
        private val encoder:OrtSession
        private val decoder:OrtSession
        private val vocabulary=context.assets.open("models/vietocr/vocab.txt").bufferedReader().use { it.readLines() }
        init {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(2)
                encoder=env.createSession(context.assets.open("models/vietocr/encoder_fp16.onnx").use { it.readBytes() },options)
                try { decoder=env.createSession(context.assets.open("models/vietocr/decoder_fp16.onnx").use { it.readBytes() },options) }
                catch(e:Exception) { encoder.close();throw e }
            }
        }
        suspend fun read(bitmap:Bitmap):Pair<String,Double> {
            val ink=trimWhiteMargins(bitmap)
            val width=(32.0*ink.width/ink.height).roundToInt().coerceIn(32,1280)
            val scaled=Bitmap.createScaledBitmap(ink,width,32,true)
            val pixels=IntArray(width*32)
            scaled.getPixels(pixels,0,width,0,0,width,32)
            if(scaled!==ink) scaled.recycle()
            if(ink!==bitmap) ink.recycle()
            val brightness=pixels.map { (Color.red(it)+Color.green(it)+Color.blue(it))/3 }
            if(brightness.max()-brightness.min()<20) return "" to 0.0
            val input=FloatArray(3*pixels.size)
            pixels.forEachIndexed { i,p ->
                input[i]=Color.red(p)/255f;input[i+pixels.size]=Color.green(p)/255f;input[i+2*pixels.size]=Color.blue(p)/255f
            }
            OnnxTensor.createTensor(env,FloatBuffer.wrap(input),longArrayOf(1,3,32,width.toLong())).use { tensor ->
                encoder.run(mapOf("image" to tensor)).use { encoded ->
                    val memory=encoded[0] as OnnxTensor
                    val ids=mutableListOf(1L)
                    val text=StringBuilder();var confidence=0.0;var count=0;var ended=false
                    for(step in 0 until 128) {
                        currentCoroutineContext().ensureActive()
                        OnnxTensor.createTensor(env,LongBuffer.wrap(ids.toLongArray()),longArrayOf(ids.size.toLong(),1)).use { tokens ->
                            decoder.run(mapOf("tokens" to tokens,"memory" to memory)).use { result ->
                                @Suppress("UNCHECKED_CAST")
                                val logits=(result[0].value as Array<FloatArray>)[0]
                                val next=logits.indices.maxBy { logits[it] }
                                if(next==2) ended=true
                                else {
                                    val max=logits[next].toDouble()
                                    confidence+=1.0/logits.sumOf { exp(it-max) };count++
                                    if(next in 4 until vocabulary.size) text.append(vocabulary[next])
                                    ids.add(next.toLong())
                                }
                            }
                        }
                        if(ended) break
                    }
                    return text.toString() to if(ended && count>0) confidence/count else 0.0
                }
            }
        }
        override fun close() { decoder.close();encoder.close() }

        private fun trimWhiteMargins(bitmap:Bitmap):Bitmap {
            val w=bitmap.width;val h=bitmap.height;val pixels=IntArray(w*h)
            bitmap.getPixels(pixels,0,w,0,0,w,h)
            var left=w;var top=h;var right=-1;var bottom=-1
            for(y in 0 until h) for(x in 0 until w) {
                val p=pixels[y*w+x]
                if((Color.red(p)*299+Color.green(p)*587+Color.blue(p)*114)/1000<180) {
                    left=minOf(left,x);right=maxOf(right,x);top=minOf(top,y);bottom=maxOf(bottom,y)
                }
            }
            if(right<left || bottom<top) return bitmap
            left=(left-2).coerceAtLeast(0);top=(top-2).coerceAtLeast(0)
            right=(right+3).coerceAtMost(w);bottom=(bottom+3).coerceAtMost(h)
            return Bitmap.createBitmap(bitmap,left,top,right-left,bottom-top)
        }
    }
}
