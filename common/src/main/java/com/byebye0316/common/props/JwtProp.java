package com.byebye0316.common.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "jwt.prop")
public class JwtProp {
    private String secret;
    private Long expireMinutes;

}
