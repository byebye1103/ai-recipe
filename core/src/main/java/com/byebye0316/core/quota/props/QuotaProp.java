package com.byebye0316.core.quota.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "quota")
public class QuotaProp {

    /** 新用户注册时赠送的初始可用额度（token），0 表示不赠送 */
    private long registerDefaultTokens = 100000L;
}
