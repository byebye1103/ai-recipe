package com.byebye0316.core.config;


import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.byebye0316.common.config.ProjectTenantLineHandler;
import com.byebye0316.core.user.util.NumericUuidIdentifierGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 租户拦截器必须在分页拦截器之前注册，先拼租户条件再分页
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new ProjectTenantLineHandler()));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));

        return interceptor;
    }

    /** 用户主键使用纯数字 UUID，其余实体沿用默认 UUID */
    @Bean
    public IdentifierGenerator numericUuidIdentifierGenerator() {
        return new NumericUuidIdentifierGenerator();
    }
}