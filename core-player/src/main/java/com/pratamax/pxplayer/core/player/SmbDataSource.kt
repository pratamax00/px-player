package com.pratamax.pxplayer.core.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import jcifs.CIFSContext
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import jcifs.smb.NtlmPasswordAuthenticator
import jcifs.smb.SmbFile
import jcifs.smb.SmbRandomAccessFile
import java.io.IOException
import java.util.Properties

@OptIn(UnstableApi::class)
class SmbDataSource(
    private val username: String = "",
    private val password: String = ""
) : BaseDataSource(/* isNetwork= */ true) {

    private var currentUri: Uri? = null
    private var smbFile: SmbFile? = null
    private var raf: SmbRandomAccessFile? = null
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    private fun buildContext(): CIFSContext {
        val props = Properties().apply {
            setProperty("jcifs.smb.client.minVersion", "SMB1")
            setProperty("jcifs.smb.client.maxVersion", "SMB311")
            setProperty("jcifs.smb.client.responseTimeout", "15000")
            setProperty("jcifs.smb.client.soTimeout", "20000")
        }
        val base = BaseContext(PropertyConfiguration(props))
        return if (username.isNotBlank()) {
            base.withCredentials(NtlmPasswordAuthenticator("", username, password))
        } else {
            base.withGuestCrendentials()
        }
    }

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        currentUri = dataSpec.uri
        try {
            val ctx = buildContext()
            val file = SmbFile(dataSpec.uri.toString(), ctx)
            val randomAccess = SmbRandomAccessFile(file, "r")
            val totalLen = randomAccess.length()
            if (dataSpec.position > 0L) {
                randomAccess.seek(dataSpec.position)
            }
            smbFile = file
            raf = randomAccess
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                dataSpec.length
            } else {
                (totalLen - dataSpec.position).coerceAtLeast(0L)
            }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: Exception) {
            throw IOException("Gagal membuka berkas SMB: ${e.message}", e)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val activeRaf = raf ?: return C.RESULT_END_OF_INPUT
        val toRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            minOf(bytesRemaining, length.toLong()).toInt()
        }
        val readCount = try {
            activeRaf.read(buffer, offset, toRead)
        } catch (e: Exception) {
            throw IOException("Gagal membaca stream SMB: ${e.message}", e)
        }
        if (readCount <= 0) return C.RESULT_END_OF_INPUT
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= readCount.toLong()
        }
        bytesTransferred(readCount)
        return readCount
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        currentUri = null
        runCatching { raf?.close() }
        raf = null
        smbFile = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }

    class Factory(
        private val username: String = "",
        private val password: String = ""
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = SmbDataSource(username, password)
    }
}
