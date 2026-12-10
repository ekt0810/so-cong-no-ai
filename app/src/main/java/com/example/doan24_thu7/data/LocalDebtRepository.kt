package com.example.doan24_thu7.data

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.util.UUID

/** The last validated ledger is retained before a new atomic commit. Recovery is explicit. */
class LocalDebtRepository(context:Context):DebtRepository {
    private val directory=context.filesDir
    private val current=AtomicFile(File(directory,"debt-ai-v1.json"))
    private val checkpoint=AtomicFile(File(directory,"debt-previous.json"))
    companion object { private val lock=Any() }
    private fun exists(file:AtomicFile)=file.baseFile.exists() || File(file.baseFile.path+".bak").exists()
    private fun read(file:AtomicFile):DebtSnapshot? {
        if(!exists(file)) return null
        val text=file.openRead().use { input ->
            val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
            while(true) {
                val count=input.read(buffer);if(count<0) break
                require(output.size()+count<=SnapshotCodec.MAX_BYTES) { "Sổ dữ liệu vượt giới hạn cục bộ" }
                output.write(buffer,0,count)
            }
            output.toString("UTF-8")
        }
        return SnapshotCodec.decode(text)
    }
    private fun encoded(data:DebtSnapshot)=SnapshotCodec.encode(data).toByteArray(Charsets.UTF_8).also {
        require(it.size<=SnapshotCodec.MAX_BYTES) { "Sổ dữ liệu vượt giới hạn cục bộ" }
    }
    private fun write(file:AtomicFile,bytes:ByteArray) {
        val stream=file.startWrite()
        try { stream.write(bytes);file.finishWrite(stream) }
        catch(e:Exception) { file.failWrite(stream);throw e }
    }
    override fun load():DebtSnapshot?=synchronized(lock) {
        val value=read(current)
        check(value!=null || !exists(checkpoint)) { "Thiếu sổ chính; cần phục hồi bản lưu trước" }
        value
    }
    override fun previous():DebtSnapshot?=synchronized(lock) { read(checkpoint) }
    override fun save(data:DebtSnapshot)=synchronized(lock) {
        val bytes=encoded(data)
        read(current)?.let { write(checkpoint,encoded(it)) }
        write(current,bytes)
    }
    override fun recover(data:DebtSnapshot)=synchronized(lock) {
        val bytes=encoded(data)
        val existing=runCatching { read(current) }
        if(existing.isSuccess) existing.getOrNull()?.let { write(checkpoint,encoded(it)) }
        else {
            // Preserve the damaged source before replacing it, even if its JSON is unreadable.
            val preserved=AtomicFile(File(directory,"debt-damaged-${UUID.randomUUID()}.json"))
            val stream=preserved.startWrite()
            try {
                current.openRead().use { it.copyTo(stream) }
                preserved.finishWrite(stream)
            } catch(e:Exception) { preserved.failWrite(stream);throw e }
        }
        write(current,bytes)
    }
}
