package com.campuscompanion.api.routes

import com.campuscompanion.api.services.AvatarStorage
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.response.respondFile
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import java.io.File

/**
 * Public reads for avatar blob files written by POST /api/users/me/avatar.
 */
fun Route.avatarRoutes() {
    get("/uploads/avatars/{name}") {
        val name = call.parameters["name"].orEmpty()
        if (name.isBlank() || name.contains("..") || name.contains('/') || name.contains('\\')) {
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid file name"))
            return@get
        }
        val file = File(AvatarStorage.rootDir, name)
        val root = AvatarStorage.rootDir.canonicalFile
        if (!file.exists() || !file.canonicalFile.path.startsWith(root.path)) {
            call.respond(HttpStatusCode.NotFound, mapOf("error" to "Avatar not found"))
            return@get
        }
        call.respondFile(file)
    }
}
