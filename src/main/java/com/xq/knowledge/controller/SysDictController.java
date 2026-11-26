package com.xq.knowledge.controller;

import com.xq.knowledge.auth.RequiresPerm;
import com.xq.knowledge.common.ApiResponse;
import com.xq.knowledge.common.PageResult;
import com.xq.knowledge.domain.bo.DictDataSaveBo;
import com.xq.knowledge.domain.bo.DictTypeSaveBo;
import com.xq.knowledge.domain.vo.DictDataVo;
import com.xq.knowledge.domain.vo.DictTypeVo;
import com.xq.knowledge.service.DictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 数据字典接口 */
@RestController
@RequestMapping("/api/system/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final DictService dictService;

    @GetMapping("/types")
    @RequiresPerm("system:dict:list")
    public ApiResponse<PageResult<DictTypeVo>> listTypes(
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(dictService.listTypes(page, size));
    }

    @PostMapping("/types")
    @RequiresPerm("system:dict:add")
    public ApiResponse<Void> createType(@Valid @RequestBody DictTypeSaveBo request) {
        dictService.createType(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/types/{dictId}")
    @RequiresPerm("system:dict:edit")
    public ApiResponse<Void> updateType(@PathVariable Long dictId, @Valid @RequestBody DictTypeSaveBo request) {
        dictService.updateType(dictId, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/types/{dictId}")
    @RequiresPerm("system:dict:remove")
    public ApiResponse<Void> deleteType(@PathVariable Long dictId) {
        dictService.deleteType(dictId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/data")
    @RequiresPerm("system:dict:list")
    public ApiResponse<PageResult<DictDataVo>> listData(
            @RequestParam String dictType,
            @RequestParam(required = false) Long page,
            @RequestParam(required = false) Long size
    ) {
        return ApiResponse.ok(dictService.listData(dictType, page, size));
    }

    @PostMapping("/data")
    @RequiresPerm("system:dict:add")
    public ApiResponse<Void> createData(@Valid @RequestBody DictDataSaveBo request) {
        dictService.createData(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/data/{dictCode}")
    @RequiresPerm("system:dict:edit")
    public ApiResponse<Void> updateData(@PathVariable Long dictCode, @Valid @RequestBody DictDataSaveBo request) {
        dictService.updateData(dictCode, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/data/{dictCode}")
    @RequiresPerm("system:dict:remove")
    public ApiResponse<Void> deleteData(@PathVariable Long dictCode) {
        dictService.deleteData(dictCode);
        return ApiResponse.ok(null);
    }
}
