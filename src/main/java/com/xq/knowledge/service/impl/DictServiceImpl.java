package com.xq.knowledge.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.common.Pages;
import com.xq.knowledge.domain.SysDictData;
import com.xq.knowledge.domain.SysDictType;
import com.xq.knowledge.domain.bo.DictDataSaveBo;
import com.xq.knowledge.domain.bo.DictTypeSaveBo;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.domain.vo.DictTypeVo;
import com.xq.knowledge.mapper.SysDictDataMapper;
import com.xq.knowledge.mapper.SysDictTypeMapper;
import com.xq.knowledge.service.DictService;
import com.xq.knowledge.utils.Text;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 数据字典维护。 */
@Service
@RequiredArgsConstructor
public class DictServiceImpl implements DictService {

    private final SysDictTypeMapper typeMapper;
    private final SysDictDataMapper dataMapper;

    @Override
    public PageResult<DictTypeVo> listTypes(Long page, Long size) {
        Page<SysDictType> result = typeMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysDictType>lambdaQuery().orderByAsc(SysDictType::getDictId));
        return PageResult.of(result, row -> new DictTypeVo(
                row.getDictId(),
                row.getDictName(),
                row.getDictType(),
                row.getStatus(),
                row.getRemark(),
                row.getCreateTime()));
    }

    @Override
    @Transactional
    public void createType(DictTypeSaveBo request) {
        String dictType = normalizeType(request.dictType());
        Text.requireFlag(request.status(), "状态不正确");
        assertTypeAvailable(dictType, null);
        SysDictType row = new SysDictType();
        row.setDictName(request.dictName().trim());
        row.setDictType(dictType);
        row.setStatus(request.status());
        row.setRemark(Text.blankToEmpty(request.remark()));
        row.setCreateTime(LocalDateTime.now());
        typeMapper.insert(row);
    }

    @Override
    @Transactional
    public void updateType(Long dictId, DictTypeSaveBo request) {
        SysDictType existing = requiredType(dictId);
        String dictType = normalizeType(request.dictType());
        Text.requireFlag(request.status(), "状态不正确");
        assertTypeAvailable(dictType, dictId);
        String oldType = existing.getDictType();
        existing.setDictName(request.dictName().trim());
        existing.setDictType(dictType);
        existing.setStatus(request.status());
        existing.setRemark(Text.blankToEmpty(request.remark()));
        existing.setUpdateTime(LocalDateTime.now());
        typeMapper.updateById(existing);
        if (!oldType.equals(dictType)) {
            dataMapper.update(null, Wrappers.<SysDictData>lambdaUpdate()
                    .set(SysDictData::getDictType, dictType)
                    .eq(SysDictData::getDictType, oldType));
        }
    }

    @Override
    @Transactional
    public void deleteType(Long dictId) {
        SysDictType existing = requiredType(dictId);
        dataMapper.delete(Wrappers.<SysDictData>lambdaQuery().eq(SysDictData::getDictType, existing.getDictType()));
        typeMapper.deleteById(dictId);
    }

    @Override
    public PageResult<DictDataVo> listData(String dictType, Long page, Long size) {
        String type = normalizeType(dictType);
        Page<SysDictData> result = dataMapper.selectPage(
                Pages.of(page, size),
                Wrappers.<SysDictData>lambdaQuery()
                        .eq(SysDictData::getDictType, type)
                        .orderByAsc(SysDictData::getDictSort)
                        .orderByAsc(SysDictData::getDictCode));
        return PageResult.of(result, row -> new DictDataVo(
                row.getDictCode(),
                row.getDictSort(),
                row.getDictLabel(),
                row.getDictValue(),
                row.getDictType(),
                row.getStatus(),
                row.getRemark()));
    }

    @Override
    @Transactional
    public void createData(DictDataSaveBo request) {
        String dictType = normalizeType(request.dictType());
        Text.requireFlag(request.status(), "状态不正确");
        requiredTypeByKey(dictType);
        SysDictData row = new SysDictData();
        row.setDictSort(request.dictSort());
        row.setDictLabel(request.dictLabel().trim());
        row.setDictValue(request.dictValue().trim());
        row.setDictType(dictType);
        row.setStatus(request.status());
        row.setRemark(Text.blankToEmpty(request.remark()));
        row.setCreateTime(LocalDateTime.now());
        dataMapper.insert(row);
    }

    @Override
    @Transactional
    public void updateData(Long dictCode, DictDataSaveBo request) {
        SysDictData existing = requiredData(dictCode);
        String dictType = normalizeType(request.dictType());
        Text.requireFlag(request.status(), "状态不正确");
        requiredTypeByKey(dictType);
        existing.setDictSort(request.dictSort());
        existing.setDictLabel(request.dictLabel().trim());
        existing.setDictValue(request.dictValue().trim());
        existing.setDictType(dictType);
        existing.setStatus(request.status());
        existing.setRemark(Text.blankToEmpty(request.remark()));
        dataMapper.updateById(existing);
    }

    @Override
    @Transactional
    public void deleteData(Long dictCode) {
        requiredData(dictCode);
        dataMapper.deleteById(dictCode);
    }

    private SysDictType requiredType(Long dictId) {
        SysDictType row = typeMapper.selectById(dictId);
        if (row == null) {
            throw new IllegalArgumentException("字典类型不存在");
        }
        return row;
    }

    private void requiredTypeByKey(String dictType) {
        SysDictType row = typeMapper.selectOne(Wrappers.<SysDictType>lambdaQuery()
                .eq(SysDictType::getDictType, dictType));
        if (row == null) {
            throw new IllegalArgumentException("字典类型不存在");
        }
    }

    private SysDictData requiredData(Long dictCode) {
        SysDictData row = dataMapper.selectById(dictCode);
        if (row == null) {
            throw new IllegalArgumentException("字典数据不存在");
        }
        return row;
    }

    private void assertTypeAvailable(String dictType, Long dictId) {
        SysDictType existing = typeMapper.selectOne(Wrappers.<SysDictType>lambdaQuery()
                .eq(SysDictType::getDictType, dictType));
        if (existing != null && (dictId == null || !existing.getDictId().equals(dictId))) {
            throw new IllegalArgumentException("字典类型已存在");
        }
    }

    private static String normalizeType(String dictType) {
        String value = dictType.trim();
        if (value.contains(" ")) {
            throw new IllegalArgumentException("字典类型不能包含空格");
        }
        return value;
    }
}
