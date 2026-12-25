package com.bingo.user.service.impl;

import com.bingo.user.service.AvatarStorageService;

import com.bingo.common.error.BusinessException;
import com.bingo.config.AppProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * 将用户头像保存到可配置的本地持久化目录，并返回可由静态资源处理器访问的相对 URL。
 */
@Service
public class AvatarStorageServiceImpl implements AvatarStorageService {
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private final Path directory;
    private final String publicPrefix;

    public AvatarStorageServiceImpl(AppProperties properties) {
        this.directory = Path.of(properties.upload().avatarDirectory()).toAbsolutePath().normalize();
        this.publicPrefix = properties.upload().publicPrefix().replaceAll("/+$", "");
    }

    @Override

    public String store(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) throw BusinessException.badRequest("请选择头像图片");
        if (file.getSize() > MAX_BYTES) throw BusinessException.badRequest("头像图片不能超过 2MB");
        try {
            byte[] bytes = file.getBytes();
            String extension = detectExtension(bytes);
            if (extension == null) throw BusinessException.badRequest("头像仅支持 JPG、PNG 或 WebP 图片");
            Files.createDirectories(directory);
            String filename = userId + "_" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Files.write(directory.resolve(filename), bytes, StandardOpenOption.CREATE_NEW);
            return publicPrefix + "/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("保存头像失败", ex);
        }
    }

    @Override

    public void delete(String url) {
        if (url == null || !url.startsWith(publicPrefix + "/")) return;
        String filename = url.substring(publicPrefix.length() + 1);
        if (filename.isBlank() || filename.contains("/") || filename.contains("\\")) return;
        try {
            Files.deleteIfExists(directory.resolve(filename));
        } catch (IOException ignored) {
            // 清理旧头像失败不影响资料更新结果。
        }
    }

    private String detectExtension(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff) return "jpg";
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e
                && bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a) return "png";
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') return "webp";
        return null;
    }
}

