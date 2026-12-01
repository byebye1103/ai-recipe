package com.byebye0316.core.tool.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI 工具配置（全局定义，超管维护）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysTool {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /** 工具编码，全局唯一 */
    private String code;

    private String name;

    /** 工具描述，供 AI 选择工具时参考 */
    private String description;

    /** 工具类型：builtin 内置，http 接口，mcp 服务 */
    private String toolType;

    /** 调用端点：http 完整 URL，mcp 服务地址 */
    private String endpoint;

    /** 扩展配置 JSON：参数 Schema、鉴权信息等 */
    private String configJson;

    private Integer sortNo;

    private Integer status;

    /** 是否二次确认：0否，1是。命中时模型调用后先中断，用户批准后才执行 */
    private Integer requireConfirm;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
