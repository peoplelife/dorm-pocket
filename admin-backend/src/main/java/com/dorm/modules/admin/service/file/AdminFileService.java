package com.dorm.modules.admin.service.file;

import com.dorm.common.exception.AppException;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.exception.SystemError;
import com.dorm.modules.admin.config.UploadProperties;
import com.dorm.modules.admin.dto.file.UploadedFile;
import com.dorm.business.catalog.mapper.CatalogAssetReferenceMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AdminFileService {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_FILE_COUNT = 10;
    private static final Set<String> ALLOWED_MIME_TYPES =
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/gif",
                    "image/webp",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final Path publicRoot;
    private final CatalogAssetReferenceMapper references;

    @Autowired
    public AdminFileService(UploadProperties properties, CatalogAssetReferenceMapper references) {
        this.publicRoot = Path.of(properties.getDirectory()).toAbsolutePath().normalize();
        this.references = references;
    }

    public AdminFileService(Path publicRoot) {
        this.publicRoot = publicRoot.toAbsolutePath().normalize();
        this.references = null;
    }

    public List<UploadedFile> upload(List<MultipartFile> files, String requestedPath) {
        if (files == null || files.isEmpty()) throw validation("请选择要上传的文件");
        if (files.size() > MAX_FILE_COUNT) throw validation("文件数量超过限制（最多10个）");
        for (MultipartFile file : files) {
            if (file == null) throw validation("请选择要上传的文件");
            if (file.getSize() > MAX_FILE_SIZE) throw validation("文件大小超过限制（最大10MB）");
            if (!ALLOWED_MIME_TYPES.contains(file.getContentType())) throw validation("不支持的文件类型");
        }

        String relativeDirectory = normalizeDirectory(requestedPath);
        Path targetDirectory = resolveInsideRoot(relativeDirectory);
        List<Path> created = new ArrayList<>();
        List<UploadedFile> results = new ArrayList<>();
        try {
            Files.createDirectories(publicRoot);
            Path realRoot = publicRoot.toRealPath();
            Files.createDirectories(targetDirectory);
            Path realDirectory = targetDirectory.toRealPath();
            if (!realDirectory.startsWith(realRoot) || realDirectory.equals(realRoot)) {
                throw validation("文件路径不合法");
            }
            for (MultipartFile file : files) {
                String extension = extension(file.getOriginalFilename());
                String filename =
                        System.currentTimeMillis()
                                + "-"
                                + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                                + extension;
                Path destination = realDirectory.resolve(filename).normalize();
                if (!destination.startsWith(realRoot)) throw validation("文件路径不合法");
                file.transferTo(destination);
                created.add(destination);
                results.add(
                        new UploadedFile(
                                "/public/" + relativeDirectory.replace('\\', '/') + "/" + filename,
                                filename,
                                file.getOriginalFilename(),
                                file.getSize(),
                                file.getContentType()));
            }
            return results;
        } catch (IOException exception) {
            for (Path path : created) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Preserve the original upload failure.
                }
            }
            throw new AppException(SystemError.FILE_UPLOAD_FAILED, null, exception);
        }
    }

    public void deleteFile(String filePath) {
        if (filePath != null && filePath.startsWith("/public/"))
            filePath = filePath.substring("/public/".length());
        Path target = resolveInsideRoot(normalizeDirectory(filePath));
        try {
            if (!Files.exists(target)) {
                throw new BizException(BusinessError.FILE_NOT_FOUND);
            }
            Path realRoot = publicRoot.toRealPath();
            Path realTarget = target.toRealPath();
            if (!realTarget.startsWith(realRoot)
                    || realTarget.equals(realRoot)
                    || !Files.isRegularFile(realTarget)) {
                throw validation("文件路径不合法");
            }
            String canonicalUrl = "/public/" + realRoot.relativize(realTarget).toString().replace('\\', '/');
            if (isReferenced(canonicalUrl, realRoot, realTarget))
                throw validation("图片仍被分类、商品或成交快照引用，不能删除");
            Files.delete(realTarget);
        } catch (IOException exception) {
            throw new AppException(SystemError.FILE_DELETE_FAILED, null, exception);
        }
    }

    private boolean isReferenced(String canonicalUrl, Path realRoot, Path realTarget) {
        if (references == null) return false; // Standalone filesystem unit tests do not use a database.
        if (references.referenced(canonicalUrl)) return true;
        // Preserve older encoded/absolute URL forms. Deletion is infrequent and must retain historical images.
        for (String reference : references.referencedUrls()) {
            try {
                String urlPath = URI.create(reference).getPath();
                if (urlPath == null || !urlPath.startsWith("/public/")) continue;
                Path candidate = realRoot.resolve(urlPath.substring("/public/".length())).normalize();
                if (candidate.startsWith(realRoot)
                        && (candidate.equals(realTarget) || Files.exists(candidate) && candidate.toRealPath().equals(realTarget)))
                    return true;
            } catch (IllegalArgumentException | IOException ignored) {
                // Malformed legacy URLs cannot name this local file; do not follow external URLs.
            }
        }
        return false;
    }

    private Path resolveInsideRoot(String relativePath) {
        Path relative = Path.of(relativePath);
        if (relative.isAbsolute()) throw validation("文件路径不合法");
        Path resolved = publicRoot.resolve(relative).normalize();
        if (resolved.equals(publicRoot) || !resolved.startsWith(publicRoot))
            throw validation("文件路径不合法");
        return resolved;
    }

    private String normalizeDirectory(String value) {
        String normalized = value == null || value.isBlank() ? "uploads" : value.trim();
        normalized = normalized.replaceAll("^[\\/]+", "");
        if (normalized.contains(":") || normalized.indexOf('\0') >= 0) throw validation("文件路径不合法");
        return normalized;
    }

    private String extension(String filename) {
        if (filename == null) return "";
        String baseName = Path.of(filename.replace('\\', '/')).getFileName().toString();
        int dot = baseName.lastIndexOf('.');
        return dot < 0 ? "" : baseName.substring(dot);
    }

    private BizException validation(String message) {
        return new BizException(BusinessError.VALIDATION_ERROR, message, null);
    }
}
