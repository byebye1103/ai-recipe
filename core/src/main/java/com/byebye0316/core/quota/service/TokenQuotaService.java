package com.byebye0316.core.quota.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.quota.dto.TokenQuota;
import com.byebye0316.core.quota.entity.UserTokenQuota;

/**
 * 用户 Token 额度管理服务（内部使用 + 管理接口）。
 */
public interface TokenQuotaService {

    /** 人员额度分页：从用户表出发补额度信息，租户上下文隔离。 */
    IPage<TokenQuota.VO> page(PageRequest page, TokenQuota.Query query);

    /** 调整额度（增减），写变动前后流水。仅超管或 TENANT_ADMIN 可调用。 */
    void adjust(TokenQuota.AdjustRequest request);

    /** 额度调整流水分页。 */
    IPage<TokenQuota.LogVO> logs(PageRequest page, String userId);

    /** 查询用户可用额度；无额度记录返回 0（表示未分配，不可用）。 */
    long availableOf(String userId);

    /** AI 调用后扣减可用额度（不写人工调整流水，由调用记录体现消耗）。 */
    void consume(String userId, long tokens);

    /** 确保用户有额度记录（首次调整为 0 初始化）。 */
    UserTokenQuota ensureQuota(String userId, String tenantId);

    /** 新用户注册时按配置初始化额度，写一条初始化流水。 */
    void initForRegister(String userId, String tenantId);
}
