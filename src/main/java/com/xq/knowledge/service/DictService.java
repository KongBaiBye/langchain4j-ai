package com.xq.knowledge.service;

import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.DictDataSaveBo;
import com.xq.knowledge.domain.bo.DictTypeSaveBo;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.domain.vo.DictTypeVo;

/** 数据字典。 */
public interface DictService {

    PageResult<DictTypeVo> listTypes(Long page, Long size);

    void createType(DictTypeSaveBo request);

    void updateType(Long dictId, DictTypeSaveBo request);

    void deleteType(Long dictId);

    PageResult<DictDataVo> listData(String dictType, Long page, Long size);

    void createData(DictDataSaveBo request);

    void updateData(Long dictCode, DictDataSaveBo request);

    void deleteData(Long dictCode);
}
