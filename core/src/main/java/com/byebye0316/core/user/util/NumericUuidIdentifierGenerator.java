package com.byebye0316.core.user.util;

import com.baomidou.mybatisplus.core.incrementer.DefaultIdentifierGenerator;
import com.byebye0316.core.user.entity.AppUser;

import java.util.UUID;

/**
 * 全局 ID 生成器：用户主键使用 20 位以内的纯数字 UUID（UUID 高低 64 位异或后取无符号十进制）；
 * 其余实体沿用 MyBatis-Plus 默认 UUID（32 位十六进制）。
 */
public class NumericUuidIdentifierGenerator extends DefaultIdentifierGenerator {

    @Override
    public String nextUUID(Object entity) {
        if (!(entity instanceof AppUser)) {
            return super.nextUUID(entity);
        }
        UUID uuid = UUID.randomUUID();
        return Long.toUnsignedString(uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits());
    }
}
