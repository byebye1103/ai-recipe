package com.byebye0316.core.dict.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.byebye0316.core.dict.convert.SysDictConvert;
import com.byebye0316.core.dict.dto.DictDto;
import com.byebye0316.common.dto.PageRequest;
import com.byebye0316.core.dict.entity.SysDict;
import com.byebye0316.core.dict.entity.SysDictType;
import com.byebye0316.common.enums.ErrorCode;
import com.byebye0316.common.exception.CustomerExpection;
import com.byebye0316.core.dict.mapper.SysDictMapper;
import com.byebye0316.core.dict.mapper.SysDictTypeMapper;
import com.byebye0316.core.dict.service.SysDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SysDictServiceImpl
        extends ServiceImpl<SysDictMapper, SysDict>
        implements SysDictService {

    private final SysDictTypeMapper sysDictTypeMapper;
    private final SysDictConvert sysDictConvert;

    @Override
    public IPage<SysDict> page(PageRequest page, DictDto.Query query) {
        return lambdaQuery()
                .eq(StringUtils.hasText(query.dictType()), SysDict::getDictType, query.dictType())
                .like(StringUtils.hasText(query.keyword()), SysDict::getDictLabel, query.keyword())
                .eq(query.status() != null, SysDict::getStatus, query.status())
                .orderByAsc(SysDict::getDictType)
                .orderByAsc(SysDict::getSortNo)
                .orderByAsc(SysDict::getDictCode)
                .page(new Page<>(page.currentPage(), page.pageSize()));
    }

    @Override
    public List<DictDto.Option> options(String type) {
        if (!StringUtils.hasText(type)) {
            return List.of();
        }
        return lambdaQuery()
                .eq(SysDict::getDictType, type)
                .eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getSortNo)
                .orderByAsc(SysDict::getDictCode)
                .list()
                .stream()
                .map(this::toOption)
                .toList();
    }

    @Override
    public Map<String, List<DictDto.Option>> options(List<String> types) {
        Map<String, List<DictDto.Option>> result = new LinkedHashMap<>();
        if (types == null) {
            return result;
        }
        for (String type : types) {
            if (StringUtils.hasText(type) && !result.containsKey(type)) {
                result.put(type, options(type));
            }
        }
        return result;
    }

    @Override
    public List<String> types() {
        // 字典类型表是权威来源；旧库尚未建类型表时回退到字典项去重
        List<String> fromType = sysDictTypeMapper.selectList(
                        new LambdaQueryWrapper<SysDictType>()
                                .eq(SysDictType::getStatus, 1)
                                .orderByAsc(SysDictType::getSortNo)
                                .orderByAsc(SysDictType::getDictType))
                .stream()
                .map(SysDictType::getDictType)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (!fromType.isEmpty()) {
            return fromType;
        }
        return lambdaQuery()
                .select(SysDict::getDictType)
                .eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getDictType)
                .list()
                .stream()
                .map(SysDict::getDictType)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    @Override
    public SysDict create(SysDict body) {
        ensureUnique(body.getDictType(), body.getDictCode(), null);
        SysDict entity = sysDictConvert.fromCreate(body);
        save(entity);
        return entity;
    }

    @Override
    public SysDict update(String id, SysDict body) {
        SysDict entity = getById(id);
        if (entity == null) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "字典项不存在");
        }
        ensureUnique(body.getDictType(), body.getDictCode(), id);
        sysDictConvert.update(body, entity);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean delete(String id) {
        return removeById(id);
    }

    private void ensureUnique(String dictType, String dictCode, String excludeId) {
        if (!StringUtils.hasText(dictType) || !StringUtils.hasText(dictCode)) {
            return;
        }
        long count = lambdaQuery()
                .eq(SysDict::getDictType, dictType)
                .eq(SysDict::getDictCode, dictCode)
                .ne(StringUtils.hasText(excludeId), SysDict::getId, excludeId)
                .count();
        if (count > 0) {
            throw new CustomerExpection(ErrorCode.PARAM_ERROR, "该类型下字典编码已存在");
        }
    }

    private DictDto.Option toOption(SysDict entity) {
        return new DictDto.Option(
                entity.getDictCode(),
                entity.getDictLabel(),
                entity.getDictValue(),
                entity.getTagType(),
                entity.getSortNo()
        );
    }
}
