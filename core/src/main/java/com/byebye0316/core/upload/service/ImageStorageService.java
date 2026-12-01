package com.byebye0316.core.upload.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

/** 图片对象存储：业务侧只保存返回的 token，不保存对象地址。 */
public interface ImageStorageService {

    /** 保存图片并返回 token（形如 img_xxx.png） */
    String store(MultipartFile file);

    /** 按 token 读取图片，非法 token 或对象不存在返回 empty */
    Optional<StoredImage> load(String token);

    /** 图片内容与类型 */
    record StoredImage(byte[] bytes, String contentType) {
    }
}
