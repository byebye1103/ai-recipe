package com.byebye0316.core.dict.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统字典项：按 dict_type 分组，供各业务页面下拉框与状态标签使用
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysDict {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /** 字典类型，如 USER_STATUS */
    @NotBlank(message = "字典类型不能为空")
    private String dictType;

    /** 类型内唯一编码，如 1 */
    @NotBlank(message = "字典编码不能为空")
    private String dictCode;

    /** 展示文案 */
    @NotBlank(message = "字典标签不能为空")
    private String dictLabel;

    /** 业务值，统一以字符串传输 */
    @NotBlank(message = "字典值不能为空")
    private String dictValue;

    /** Element Plus 标签类型：success / warning / danger / info / primary */
    private String tagType;

    private Integer sortNo;

    /** 0停用，1启用 */
    private Integer status;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
