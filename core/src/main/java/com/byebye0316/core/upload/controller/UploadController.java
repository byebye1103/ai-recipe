package com.byebye0316.core.upload.controller;

import com.byebye0316.common.result.Result;
import com.byebye0316.core.upload.service.ImageStorageService;
import com.byebye0316.core.upload.service.ImageStorageService.StoredImage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
@Tag(name = "图片上传", description = "上传返回 token，业务侧存储 token；通过 token 读取图片")
public class UploadController {

    private final ImageStorageService imageStorageService;

    @Operation(summary = "上传图片", description = "返回图片 token，业务表只需存储该字符串")
    @PostMapping("/image")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(imageStorageService.store(file));
    }

    @Operation(summary = "按 token 获取图片")
    @GetMapping("/image/{token:.+}")
    public ResponseEntity<byte[]> image(@PathVariable String token) {
        Optional<StoredImage> image = imageStorageService.load(token);
        if (image.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.get().contentType()))
                .cacheControl(CacheControl.noCache())
                .body(image.get().bytes());
    }
}
