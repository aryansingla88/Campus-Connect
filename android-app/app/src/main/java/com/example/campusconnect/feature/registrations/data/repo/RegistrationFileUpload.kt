package com.example.campusconnect.feature.registrations.data.repo

import android.net.Uri
import com.example.campusconnect.CampusConnectApplication
import com.example.campusconnect.feature.registrations.model.AttachedFile
import com.example.campusconnect.feature.registrations.data.remote.requireRegistrationData
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

internal suspend fun uploadRegistrationFiles(
    api: com.example.campusconnect.feature.registrations.data.remote.RegistrationApi,
    registrationId: Int,
    files: Map<Int, AttachedFile>,
) {
    if (files.isEmpty()) return
    val resolver = CampusConnectApplication.instance.contentResolver
    files.forEach { (fieldId, attached) ->
        val uri = Uri.parse(attached.uri)
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Couldn't read ${attached.name}. Please select it again.")
        require(bytes.isNotEmpty()) { "${attached.name} is empty." }
        require(bytes.size <= 10 * 1024 * 1024) { "${attached.name} exceeds the 10 MB limit." }
        val extension = attached.name.substringAfterLast('.', "").lowercase()
        require(extension in setOf("pdf", "doc", "docx", "jpg", "jpeg", "png")) {
            "Allowed files: PDF, DOC, DOCX, JPG, JPEG and PNG."
        }
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", attached.name, body)
        api.uploadRegistrationFile(registrationId, fieldId, part)
            .requireRegistrationData("Couldn't upload ${attached.name}.")
    }
}
