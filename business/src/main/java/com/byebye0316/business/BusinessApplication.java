package com.byebye0316.business;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan({
        "com.byebye0316.core.user.mapper",
        "com.byebye0316.core.role.mapper",
        "com.byebye0316.core.menu.mapper",
        "com.byebye0316.core.tenant.mapper",
        "com.byebye0316.core.dict.mapper",
        "com.byebye0316.core.tool.mapper",
        "com.byebye0316.core.quota.mapper",
        "com.byebye0316.core.notification.mapper",
        "com.byebye0316.business.ai.persist.mapper",
        "com.byebye0316.business.receipt.persist.mapper"
})
@SpringBootApplication(
        scanBasePackages = "com.byebye0316"

)
public class BusinessApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                BusinessApplication.class,
                args
                             );
    }

}
