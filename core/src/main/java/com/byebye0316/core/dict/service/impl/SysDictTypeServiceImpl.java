package com.byebye0316.core.dict.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.dict.convert.SysDictTypeConvert;
import com.byebye0316.core.dict.dto.DictDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.dict.entity.SysDict;
import com.byebye0316.core.dict.entity.SysDictType;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.dict.mapper.SysDictMapper;
import com.byebye0316.core.dict.mapper.SysDictTypeMapper;
import com.byebye0316.core.dict.service.SysDictTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysDictTypeServiceImpl
        extends ServiceImpl<SysDictTypeMapper, SysDictType>
        implements SysDictTypeService {

    private final SysDictMapper sysDictMapper;
    private final SysDictTypeConvert sysDictTypeConvert;

    @Override
    public IPage<SysDictType> page(PageRequest page, DictDto.TypeQuery query) {
        IPage<SysDictType> result = lambdaQuery()
                .and(StringUtils.hasText(query.keyword()),
                        wrapper -> wrapper.like(SysDictType::getDictName, query.keyword())
                                .or()
                                .like(SysDictType::getDictType, query.keyword()))
                .eq(query.status() != null, SysDictType::getStatus, query.status())
                .orderByAsc(SysDictType::getSortNo)
                .orderByAsc(SysDictType::getDictType)
                .page(new Page<>(page.currentPage(), page.pageSize()));
        fillItemCount(result.getRecords());
        return result;
    }

    /** 统计每个字典名下的字典项数量，供列表页展示 */
    private void fillItemCount(List<SysDictType> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<String, Long> counts = sysDictMapper.selectList(
                        new LambdaQueryWrapper<SysDict>().select(SysDict::getDictType))
                .stream()
                .filter(item -> StringUtils.hasText(item.getDictType()))
                .collect(Collectors.groupingBy(SysDict::getDictType, Collectors.counting()));
        for (SysDictType type : records) {
            type.setItemCount(counts.getOrDefault(type.getDictType(), 0L));
        }
    }

    @Override
    public List<SysDict> items(String id) {
        SysDictType type = getById(id);
        if (type == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典类型不存在");
        }
        return sysDictMapper.selectList(
                new LambdaQueryWrapper<SysDict>()
                        .eq(SysDict::getDictType, type.getDictType())
                        .orderByAsc(SysDict::getSortNo)
                        .orderByAsc(SysDict::getDictCode));
    }

    @Override
    public List<SysDictType> enabled() {
        return lambdaQuery()
                .eq(SysDictType::getStatus, 1)
                .orderByAsc(SysDictType::getSortNo)
                .orderByAsc(SysDictType::getDictType)
                .list();
    }

    @Override
    public List<SysDictType> all() {
        return lambdaQuery()
                .orderByAsc(SysDictType::getSortNo)
                .orderByAsc(SysDictType::getDictType)
                .list();
    }

    @Override
    public SysDictType create(SysDictType body) {
        ensureUnique(body.getDictName(), body.getDictType(), null);
        SysDictType entity = sysDictTypeConvert.fromCreate(body);
        save(entity);
        return entity;
    }

    @Override
    public SysDictType update(String id, SysDictType body) {
        SysDictType entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典类型不存在");
        }
        ensureUnique(body.getDictName(), body.getDictType(), id);
        if (!entity.getDictType().equals(body.getDictType())) {
            Long count = sysDictMapper.selectCount(
                    new LambdaQueryWrapper<SysDict>().eq(SysDict::getDictType, entity.getDictType()));
            if (count != null && count > 0) {
                throw new CustomerExpection(ErrorCode.PARAM_ERROR, "该类型下已有字典项，不能修改类型标识");
            }
        }
        sysDictTypeConvert.update(body, entity);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean delete(String id) {
        SysDictType entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典类型不存在");
        }
        Long count = sysDictMapper.selectCount(
                new LambdaQueryWrapper<SysDict>().eq(SysDict::getDictType, entity.getDictType()));
        if (count != null && count > 0) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "该类型下仍有字典项，请先删除字典项");
        }
        return removeById(id);
    }

    private void ensureUnique(String dictName, String dictType, String excludeId) {
        if (!StringUtils.hasText(dictName) || !StringUtils.hasText(dictType)) {
            return;
        }
        long nameCount = lambdaQuery()
                .eq(SysDictType::getDictName, dictName)
                .ne(StringUtils.hasText(excludeId), SysDictType::getId, excludeId)
                .count();
        if (nameCount > 0) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典名称已存在");
        }
        long typeCount = lambdaQuery()
                .eq(SysDictType::getDictType, dictType)
                .ne(StringUtils.hasText(excludeId), SysDictType::getId, excludeId)
                .count();
        if (typeCount > 0) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典类型标识已存在");
        }
    }
}
