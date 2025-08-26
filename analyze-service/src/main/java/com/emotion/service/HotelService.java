package com.emotion.service;

import com.emotion.domain.document.HotelDocument;
import com.emotion.domain.dto.SearchDTO;
import com.emotion.domain.entity.Hotel;
import com.baomidou.mybatisplus.extension.service.IService;
import com.emotion.domain.vo.HotelFacetVO;
import com.emotion.domain.vo.HotelVO;
import com.emotion.page.EmotionPage;

import java.io.IOException;
import java.util.List;

public interface HotelService extends IService<Hotel>{


    Boolean createIndex();

    void createHotelDoc();

    HotelDocument searchHotelDoc();

    void deleteHotelDoc();

    void updateHotelDoc();

    void batchAddHotelDoc();

    void batchDeleteHotelDoc();

    List<HotelDocument> matchAll();

    List<HotelDocument> matchField(String keyword);

    List<HotelDocument> matchFieldWithClient(String keyword);

    List<HotelDocument> rangeMatch();

    List<HotelDocument> rangeMatchWithClient();

    List<HotelDocument> compoundMatch(Integer pageNum, Integer pageSize);

    List<HotelDocument> compoundMatchByClient(Integer pageNum, Integer pageSize);

    List<HotelDocument> matchHighLight(String keyword);

    EmotionPage<HotelDocument> listByCondition(SearchDTO dto);

    EmotionPage<HotelDocument> listByConditionByClient(SearchDTO dto);


    EmotionPage<HotelVO> nearlyHotel(Integer pageNum, Integer pageSize, String searchVal, String location, String sortField);

    EmotionPage<HotelVO> listWithScore(SearchDTO dto);

    void bucket();

    HotelFacetVO getFilterConditions(SearchDTO dto);

    List<String> getSuggestions(String key);
}
