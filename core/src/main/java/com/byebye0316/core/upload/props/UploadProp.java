package com.byebye0316.core.upload.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProp {

    /** RustFS S3 API 地址 */
    private String endpoint = "http://localhost:9000";

    /** S3 区域，RustFS 默认可用 us-east-1 */
    private String region = "us-east-1";

    private String accessKey = "rustfsadmin";

    private String secretKey = "rustfsadmin";

    /** 图片对象所在 bucket，不存在时自动创建 */
    private String bucket = "saas-images";

    /** 单张图片最大体积（MB） */
    private long maxSizeMb = 5;
}
