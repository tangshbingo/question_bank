package com.bingo.user.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 头像文件存储业务接口。
 *
 * @author tangsh
 * @since 2026-12-24
 */
public interface AvatarStorageService {
    String store(Long userId, MultipartFile file);

    void delete(String url);
}
