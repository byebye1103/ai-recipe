package com.byebye0316.core.dict.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.byebye0316.core.dict.dto.DictDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.dict.entity.SysDict;
import com.byebye0316.core.dict.entity.SysDictType;

import java.util.List;

public interface SysDictTypeService extends IService<SysDictType> {

    /** 字典类型管理页分页查询 */
    IPage<SysDictType> page(PageRequest page, DictDto.TypeQuery query);

    /** 启用的字典类型，供下拉与选项加载使用 */
    List<SysDictType> enabled();

    /** 全部字典类型，供管理页左侧列表使用 */
    List<SysDictType> all();

    /** 某个字典类型下的全部 key/value 字典项，按排序号 */
    List<SysDict> items(String id);

    SysDictType create(SysDictType body);

    SysDictType update(String id, SysDictType body);

    boolean delete(String id);
}
