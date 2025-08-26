package com.emotion.controller;

import com.emotion.domain.document.HotelDocument;
import com.emotion.domain.dto.SearchDTO;
import com.emotion.domain.vo.HotelFacetVO;
import com.emotion.domain.vo.HotelVO;
import com.emotion.page.EmotionPage;
import com.emotion.rest.RestResponse;
import com.emotion.service.HotelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "酒店搜索服务")
@RequestMapping("/api/hotel")
@RestController
@RequiredArgsConstructor
public class HotelSearchController {

    private final HotelService hotelService;

    @Operation(summary = "测试专用，创建索引")
    @PostMapping("/create/index")
    public RestResponse<Boolean> createIndex() {
        return RestResponse.success(hotelService.createIndex());
    }

    @Operation(summary = "测试专用，写入单条文档数据")
    @PostMapping("/create/hotelDoc")
    public RestResponse<Object> createHotelDoc() {
        hotelService.createHotelDoc();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，查询单条文档数据")
    @GetMapping("/search/hotelDoc")
    public RestResponse<HotelDocument> searchHotelDoc() {
        return RestResponse.success(hotelService.searchHotelDoc());
    }

    @Operation(summary = "测试专用，删除单条文档数据")
    @PostMapping("/delete/hotelDoc")
    public RestResponse<Object> deleteHotelDoc() {
        hotelService.deleteHotelDoc();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，更新单条文档数据")
    @PostMapping("/update/hotelDoc")
    public RestResponse<Object> updateHotelDoc() {
        hotelService.updateHotelDoc();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，批量新增文档数据")
    @PostMapping("/batch/hotelDoc")
    public RestResponse<Object> batchAddHotelDoc() {
        hotelService.batchAddHotelDoc();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，批量删除文档数据")
    @PostMapping("/batch/delete/hotelDoc")
    public RestResponse<Object> batchDeleteHotelDoc() {
        hotelService.batchDeleteHotelDoc();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，查询全部，match_all")
    @GetMapping("/match/all")
    public RestResponse<List<HotelDocument>> matchAll() {
        return RestResponse.success(hotelService.matchAll());
    }

    @Operation(summary = "测试专用，精确匹配")
    @GetMapping("/match/field")
    public RestResponse<List<HotelDocument>> matchField(@RequestParam String keyword) {
        return RestResponse.success(hotelService.matchField(keyword));
    }

    @Operation(summary = "测试专用，范围查询，价格匹配")
    @GetMapping("/match/range")
    public RestResponse<List<HotelDocument>> rangeMatch() {
        return RestResponse.success(hotelService.rangeMatch());
    }

    @Operation(summary = "测试专用，复合查询")
    @GetMapping("/match/compound")
    public RestResponse<List<HotelDocument>> compoundMatch(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                           @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return RestResponse.success(hotelService.compoundMatchByClient(pageNum, pageSize));
    }

    @Operation(summary = "测试专用，高亮处理")
    @GetMapping("/match/highLight")
    public RestResponse<List<HotelDocument>> matchHighLight(@RequestParam String keyword) {
        return RestResponse.success(hotelService.matchHighLight(keyword));
    }

    @Operation(summary = "测试专用，酒店搜索")
    @GetMapping("/list")
    public RestResponse<EmotionPage<HotelDocument>> listByCondition(@RequestParam(value = "searchVal", required = false) String searchVal,
                                                                    @RequestParam(value = "city", required = false) String city,
                                                                    @RequestParam(value = "starName", required = false) String starName,
                                                                    @RequestParam(value = "brand", required = false) String brand,
                                                                    @RequestParam(value = "priceType", required = false) Integer priceType,
                                                                    @RequestParam(value = "sortField", required = false) String sortField,
                                                                    @RequestParam(value = "pageNum") Integer pageNum,
                                                                    @RequestParam(value = "pageSize") Integer pageSize) {
        SearchDTO dto = SearchDTO.builder().searchVal(searchVal).city(city)
                .starName(starName).brand(brand).priceType(priceType)
                .sortField(sortField).build();
        dto.setPageNum(pageNum);
        dto.setPageSize(pageSize);
        return RestResponse.success(hotelService.listByConditionByClient(dto));
    }

    @Operation(summary = "测试专用，附近的酒店")
    @GetMapping("/nearly/hotel")
    public RestResponse<EmotionPage<HotelVO>> nearlyHotel(@RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                          @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
                                                          @RequestParam(value = "searchVal", required = false) String searchVal,
                                                          @RequestParam(value = "location", required = false) String location,
                                                          @RequestParam(value = "sortField", required = false) String sortField) {
        return RestResponse.success(hotelService.nearlyHotel(pageNum, pageSize, searchVal, location, sortField));
    }

    @Operation(summary = "测试专用，酒店搜索带广告置顶")
    @GetMapping("/list/adTop")
    public RestResponse<EmotionPage<HotelVO>> listWithScore(@RequestParam(value = "searchVal", required = false) String searchVal,
                                                            @RequestParam(value = "city", required = false) String city,
                                                            @RequestParam(value = "starName", required = false) String starName,
                                                            @RequestParam(value = "brand", required = false) String brand,
                                                            @RequestParam(value = "priceType", required = false) Integer priceType,
                                                            @RequestParam(value = "sortField", required = false) String sortField,
                                                            @RequestParam(value = "pageNum") Integer pageNum,
                                                            @RequestParam(value = "pageSize") Integer pageSize) {
        SearchDTO dto = SearchDTO.builder().searchVal(searchVal).city(city)
                .starName(starName).brand(brand).priceType(priceType)
                .sortField(sortField).build();
        dto.setPageNum(pageNum);
        dto.setPageSize(pageSize);
        return RestResponse.success(hotelService.listWithScore(dto));
    }

    @Operation(summary = "测试专用，bucket聚合")
    @GetMapping("/stats/bucket")
    public RestResponse<Object> bucket() {
        hotelService.bucket();
        return RestResponse.success();
    }

    @Operation(summary = "测试专用，酒店筛选条件聚合,用于展示页面上的筛选条件")
    @GetMapping("/get/filterConditions")
    public RestResponse<HotelFacetVO> filterConditions(@RequestParam(value = "searchVal", required = false) String searchVal,
                                                       @RequestParam(value = "priceType", required = false) Integer priceType) {
        SearchDTO dto = SearchDTO.builder().searchVal(searchVal).priceType(priceType).build();
        return RestResponse.success(hotelService.getFilterConditions(dto));
    }

    @Operation(summary = "自动补全")
    @GetMapping("/get/suggestions")
    public RestResponse<List<String>> getSuggestions(@RequestParam(value = "key") String key) {
        return RestResponse.success(hotelService.getSuggestions(key));
    }
}
