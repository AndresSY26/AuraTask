package com.example.utils

import android.content.Context
import android.util.Base64
import com.example.data.TaskEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object BackupManager {

    private const val PASSPHRASE = "MisTareasAppSecretBackupPassphrase_2026!"
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val tasksListType = Types.newParameterizedType(List::class.java, TaskEntity::class.java)
    private val adapter = moshi.adapter<List<TaskEntity>>(tasksListType)

    private fun getSecretKey(): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(PASSPHRASE.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    /**
     * Serializes the tasks list to JSON and encrypts it using AES.
     * Returns a Base64-encoded string representing (16-byte random IV + encrypted JSON data).
     */
    fun createBackupString(tasks: List<TaskEntity>): String? {
        return try {
            val jsonString = adapter.toJson(tasks) ?: return null
            
            val secretKey = getSecretKey()
            val cipher = Cipher.getInstance(ALGORITHM)
            
            val ivBytes = ByteArray(16)
            SecureRandom().nextBytes(ivBytes)
            val ivSpec = IvParameterSpec(ivBytes)
            
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec)
            val encryptedBytes = cipher.doFinal(jsonString.toByteArray(Charsets.UTF_8))
            
            val combined = ivBytes + encryptedBytes
            Base64.encodeToString(combined, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Decrypts the Base64 backup string and deserializes it back to a list of TaskEntity.
     */
    fun parseBackupString(backupData: String): List<TaskEntity>? {
        return try {
            val combined = Base64.decode(backupData, Base64.DEFAULT)
            if (combined.size < 17) return null
            
            val ivBytes = combined.sliceArray(0 until 16)
            val encryptedBytes = combined.sliceArray(16 until combined.size)
            
            val secretKey = getSecretKey()
            val cipher = Cipher.getInstance(ALGORITHM)
            val ivSpec = IvParameterSpec(ivBytes)
            
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
            val decryptedBytes = cipher.doFinal(encryptedBytes)
            
            val jsonString = String(decryptedBytes, Charsets.UTF_8)
            adapter.fromJson(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Creates a temporary file under cache/backups/ and shares it.
     */
    fun prepareBackupFileForShare(context: Context, tasks: List<TaskEntity>): File? {
        return try {
            val backupData = createBackupString(tasks) ?: return null
            val backupsDir = File(context.cacheDir, "backups")
            if (!backupsDir.exists()) {
                backupsDir.mkdirs()
            }
            val tempFile = File(backupsDir, "mis_tareas_backup_encriptado.json")
            tempFile.writeText(backupData)
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
