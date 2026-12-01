package com.byebye0316.core.dict.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 字典类型：一个字典名下面挂多条 key/value 字典项。
 * dict_type 同时是 sys_dict.dict_type 的外键标识。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SysDictType {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /** 字典名称，如 用户状态 */
    @NotBlank(message = "字典名称不能为空")
    private String dictName;

    /** 类型标识，如 USER_STATUS */
    @NotBlank(message = "字典类型标识不能为空")
    private String dictType;

    private Integer sortNo;

    /** 0停用，1启用 */
    private Integer status;

    private String remark;

    /** 字典项数量，列表页展示用，不入库 */
    @TableField(exist = false)
    private Long itemCount;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
