package com.xq.knowledge.service;

import com.xq.knowledge.domain.bo.DictDataSaveBo;
import com.xq.knowledge.domain.bo.DictTypeSaveBo;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.domain.vo.DictTypeVo;

import java.util.List;

/** 数据字典。 */
public interface DictService {

    List<DictTypeVo> listTypes();

    void createType(DictTypeSaveBo request);

    void updateType(Long dictId, DictTypeSaveBo request);

    void deleteType(Long dictId);

    List<DictDataVo> listData(String dictType);

    void createData(DictDataSaveBo request);

    void updateData(Long dictCode, DictDataSaveBo request);

    void deleteData(Long dictCode);
}
