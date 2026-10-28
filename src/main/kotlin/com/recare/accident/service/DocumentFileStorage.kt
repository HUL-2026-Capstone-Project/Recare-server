package com.recare.accident.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.FileSystemResource
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.StandardOpenOption
import java.util.EnumSet
import java.util.UUID

/** 로컬 영속 볼륨 어댑터. 외부 API에는 저장 경로를 노출하지 않는다. */
@Component
class DocumentFileStorage(
    @Value("\${recare.documents.storage-root}") storageRoot: String
) : DocumentStorage {
    private val root: Path = Paths.get(storageRoot).toAbsolutePath().normalize()

    override fun store(caseId: Long, extension: String, bytes: ByteArray): String {
        val key = "$caseId/${UUID.randomUUID()}.$extension"
        val target = resolve(key)
        Files.createDirectories(root)
        setOwnerOnlyPermissions(root, directory = true)
        Files.createDirectories(target.parent)
        setOwnerOnlyPermissions(target.parent, directory = true)
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
            setOwnerOnlyPermissions(target, directory = false)
        } catch (exception: Exception) {
            Files.deleteIfExists(target)
            throw exception
        }
        return key
    }

    override fun load(key: String): StoredDocumentFile {
        val path = resolve(key)
        if (!Files.isRegularFile(path)) {
            throw NoSuchElementException("서류 파일을 찾을 수 없습니다.")
        }
        return StoredDocumentFile(FileSystemResource(path), Files.size(path))
    }

    override fun delete(key: String) {
        Files.deleteIfExists(resolve(key))
    }

    private fun setOwnerOnlyPermissions(path: Path, directory: Boolean) {
        runCatching {
            val permissions = if (directory) {
                EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE)
            } else {
                EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
            }
            Files.setPosixFilePermissions(path, permissions)
        }.onFailure { if (it !is UnsupportedOperationException) throw it }
    }

    private fun resolve(key: String): Path {
        require(key.matches(Regex("[0-9]+/[a-f0-9-]+\\.(pdf|jpg|png)"))) { "잘못된 저장 키입니다." }
        val path = root.resolve(key).normalize()
        require(path.startsWith(root)) { "잘못된 저장 경로입니다." }
        return path
    }
}
