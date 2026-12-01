package com.byebye0316.core.dict.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.core.dict.dto.DictDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.dict.entity.SysDict;

import java.util.List;
import java.util.Map;

public interface SysDictService extends IService<SysDict> {

    /** 字典管理页分页查询 */
    IPage<SysDict> page(PageRequest page, DictDto.Query query);

    /** 单个类型的启用选项 */
    List<DictDto.Option> options(String type);

    /** 批量返回多个类型的启用选项 */
    Map<String, List<DictDto.Option>> options(List<String> types);

    /** 已启用的字典类型列表，供管理页筛选 */
    List<String> types();

    SysDict create(SysDict body);

    SysDict update(String id, SysDict body);

    boolean delete(String id);
}
