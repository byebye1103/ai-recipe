package com.byebye0316.core.dict.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public class DictDto {

    /** 字典管理页查询条件 */
    public record Query(
            @Schema(description = "字典类型") String dictType,
            @Schema(description = "标签关键字") String keyword,
            @Schema(description = "状态：0停用，1启用") Integer status
    ) {
    }

    /** 字典类型管理页查询条件 */
    public record TypeQuery(
            @Schema(description = "字典名称或标识关键字") String keyword,
            @Schema(description = "状态：0停用，1启用") Integer status
    ) {
    }

    /** 前端下拉框与表格标签直接使用的数据结构 */
    public record Option(
            String code,
            String label,
            String value,
            String tagType,
            Integer sortNo
    ) {
    }
}
