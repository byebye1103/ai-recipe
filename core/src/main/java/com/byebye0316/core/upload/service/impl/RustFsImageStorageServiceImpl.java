package com.byebye0316.core.upload.service.impl;

import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.upload.props.UploadProp;
import com.byebye0316.core.upload.service.ImageStorageService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** RustFS（S3 兼容）图片存储实现。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RustFsImageStorageServiceImpl implements ImageStorageService {

    private static final Set<String> ALLOWED_EXT = Set.of("png", "jpg", "jpeg", "gif", "webp", "bmp");
    private static final Pattern TOKEN_PATTERN = Pattern.compile("img_[0-9a-f]{32}\\.[a-z0-9]{2,5}");

    private final S3Client s3Client;
    private final UploadProp uploadProp;

    @PostConstruct
    public void ensureBucket() {
        try {
            s3Client.headBucket(request -> request.bucket(uploadProp.getBucket()));
        } catch (NoSuchBucketException exception) {
            s3Client.createBucket(request -> request.bucket(uploadProp.getBucket()));
            log.info("RustFS bucket created: {}", uploadProp.getBucket());
        } catch (Exception exception) {
            log.warn("RustFS unavailable at {}: {}", uploadProp.getEndpoint(), exception.getMessage());
        }
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "图片不能为空");
        }
        String ext = extensionOf(file);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "仅支持 png/jpg/jpeg/gif/webp/bmp 图片");
        }
        if (file.getSize() > uploadProp.getMaxSizeMb() * 1024 * 1024) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "图片不能超过 " + uploadProp.getMaxSizeMb() + "MB");
        }
        String token = "img_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(uploadProp.getBucket())
                            .key(token)
                            .contentType("image/" + ext)
                            .build(),
                    RequestBody.fromBytes(file.getBytes())
            );
        } catch (IOException | RuntimeException exception) {
            log.error("Upload image to RustFS failed", exception);
            throw new CustomerExpection(ErrorCode.SYSTEM_ERROR, "图片上传失败");
        }
        return token;
    }

    @Override
    public Optional<StoredImage> load(String token) {
        if (!StringUtils.hasText(token) || !TOKEN_PATTERN.matcher(token).matches()) {
            return Optional.empty();
        }
        try {
            byte[] bytes = s3Client.getObject(
                    GetObjectRequest.builder()
                            .bucket(uploadProp.getBucket())
                            .key(token)
                            .build()
            ).readAllBytes();
            MediaType type = MediaTypeFactory.getMediaType(token).orElse(MediaType.APPLICATION_OCTET_STREAM);
            return Optional.of(new StoredImage(bytes, type.toString()));
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private String extensionOf(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (StringUtils.hasText(name) && name.contains(".")) {
            return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        String type = file.getContentType();
        if (type != null && type.startsWith("image/")) {
            return type.substring("image/".length()).replace("jpeg", "jpg").toLowerCase(Locale.ROOT);
        }
        return "";
    }
}
