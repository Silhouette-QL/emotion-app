package com.emotion.service.impl;

import cn.hutool.core.util.StrUtil;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.*;
import co.elastic.clients.elasticsearch._types.aggregations.*;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggestOption;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.Suggestion;
import co.elastic.clients.json.JsonData;
import com.emotion.domain.dto.SearchDTO;
import com.emotion.domain.vo.HotelFacetVO;
import com.emotion.domain.vo.HotelVO;
import com.emotion.page.EmotionPage;
import jakarta.annotation.Resource;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.*;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import com.emotion.domain.document.HotelDocument;
import com.emotion.exception.RestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightFieldParameters;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.mapper.HotelMapper;
import com.emotion.domain.entity.Hotel;
import com.emotion.service.HotelService;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelServiceImpl extends ServiceImpl<HotelMapper, Hotel> implements HotelService {

    private final ElasticsearchOperations esOperations;

    private final HotelMapper baseMapper;

    @Resource
    private ElasticsearchClient elasticsearchClient;

    @Override
    public Boolean createIndex() {
        IndexOperations indexOps = esOperations.indexOps(HotelDocument.class);
        boolean exists = indexOps.exists(); // 验证当前索引是否存在
        if (!exists) { // 若不存在则创建索引，并建立映射关系
            try {
                indexOps.create();
                indexOps.putMapping(indexOps.createMapping(HotelDocument.class));
                String indexName = indexOps.getInformation().get(0).getName();
                log.info(">>>>>>>>>索引以及映射创建成功，索引名{}", indexName);
                return true;
            } catch (Exception e) {
                throw new RestException(e.getMessage());
            }

        }
        return false;
    }

    @Override
    public void createHotelDoc() {
        Long hotelId = 36934L;
        Hotel hotel = baseMapper.selectById(hotelId);
        HotelDocument hotelDocument = new HotelDocument();
        hotelDocument.setId(hotel.getId().toString());
        hotelDocument.setCity(hotel.getCity());
        hotelDocument.setBrand(hotel.getBrand());
        hotelDocument.setAddress(hotel.getAddress());
        hotelDocument.setBusiness(hotel.getBusiness());
        hotelDocument.setName(hotel.getName());
        hotelDocument.setPrice(hotel.getPrice());
        hotelDocument.setScore(hotel.getScore());
        hotelDocument.setPic(hotel.getPic());
        hotelDocument.setStarName(hotel.getStarName());
        GeoPoint location = new GeoPoint(Double.parseDouble(hotel.getLatitude()), Double.parseDouble(hotel.getLongitude()));
        hotelDocument.setLocation(location);
        HotelDocument savedDoc = esOperations.save(hotelDocument);
        System.out.println("数据写入成功：" + savedDoc.getName());
    }

    @Override
    public HotelDocument searchHotelDoc() {
        String id = "36934";
        return esOperations.get(id, HotelDocument.class);
    }

    @Override
    public void deleteHotelDoc() {
        esOperations.delete("36934", HotelDocument.class);
    }

    @Override
    public void updateHotelDoc() {
        String id = "36934";
        HotelDocument hotelDocument = esOperations.get(id, HotelDocument.class);
        assert hotelDocument != null;
        hotelDocument.setName("7天连锁酒店(上海宝山路地铁站店旁)");
        esOperations.update(hotelDocument);
    }

    @Override
    public void batchAddHotelDoc() {
        List<HotelDocument> hotelDocs = getHotelDocuments();
        List<IndexQuery> queries = hotelDocs.stream().map(doc -> {
            IndexQuery iq = new IndexQuery();
            iq.setId(doc.getId());
            iq.setObject(doc);
            return iq;
        }).toList();
        esOperations.bulkIndex(queries, HotelDocument.class);
    }


    @Override
    public void batchDeleteHotelDoc() {
        List<HotelDocument> hotelDocuments = getHotelDocuments();
        List<String> ids = hotelDocuments.stream().map(HotelDocument::getId).toList();
        Query query = NativeQuery.builder().withQuery(b -> b.ids(i -> i.values(ids))).build();

        esOperations.delete(query, HotelDocument.class);
    }

    @Override
    public List<HotelDocument> matchAll() {
        NativeQuery query = NativeQuery.builder().withQuery(q -> q.matchAll(m -> m)).build();
        SearchHits<HotelDocument> searchHits = esOperations.search(query, HotelDocument.class);
        List<HotelDocument> res = searchHits.stream().map(SearchHit::getContent).toList();
        if (res.isEmpty()) return List.of();
        return res;
    }

    @Override
    public List<HotelDocument> matchField(String keyword) {
        NativeQuery query = NativeQuery.builder().withQuery(q -> q.match(m -> m.field("all").query(keyword))).build();
        List<HotelDocument> res = esOperations.search(query, HotelDocument.class).stream().map(SearchHit::getContent).toList();
        if (res.isEmpty()) return List.of();
        return res;
    }

    @Override
    public List<HotelDocument> matchFieldWithClient(String keyword) {
        MatchQuery.Builder match = new MatchQuery.Builder();
        match.field("all").query(keyword).build();
        try {
            SearchResponse<HotelDocument> searchResponse = elasticsearchClient.search(s -> s.index("hotel")
                            .size(10)
                            .query(q -> q.match(match.build()))
                            .trackTotalHits(t -> t.enabled(true)),
                    HotelDocument.class);
            return searchResponse.hits().hits().stream().map(Hit::source).toList();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<HotelDocument> rangeMatch() {
        NativeQuery query = NativeQuery.builder().withQuery(q -> q.range(r -> r
                        .field("price")
                        .gt(JsonData.of(1000))
                        .lt(JsonData.of(3000))))
                .build();
        return esOperations.search(query, HotelDocument.class).stream().map(SearchHit::getContent).toList();
    }

    @Override
    public List<HotelDocument> rangeMatchWithClient() {
        try {
            SearchResponse<HotelDocument> searchResponse = elasticsearchClient.search(s -> s.index("hotel")
                    .query(q -> q.range(r -> r.field("price")
                            .gt(JsonData.of(1000))
                            .lt(JsonData.of(3000)))), HotelDocument.class);
            return searchResponse.hits().hits().stream().map(Hit::source).toList();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<HotelDocument> compoundMatch(Integer pageNum, Integer pageSize) {
        PageRequest pageable = PageRequest.of((pageNum - 1) * pageSize, pageSize);
        NativeQuery query = NativeQuery.builder().withQuery(q -> q.bool(b -> b
                        .must(m -> m.term(t -> t.field("city").value("上海")))
                        .should(s -> s.term(t -> t.field("brand").value("皇冠假日")))
                        .should(s -> s.term(t -> t.field("brand").value("华美达")))
                        .minimumShouldMatch("1")
                        .mustNot(m -> m.range(r -> r.field("price").lte(JsonData.of(500))))
                        .filter(m -> m.range(r -> r.field("score").gte(JsonData.of(45))))
                )).withSort(s -> s.field(f -> f.field("price").order(SortOrder.Asc)))
                .withPageable(pageable).build();
        return esOperations.search(query, HotelDocument.class).stream().map(SearchHit::getContent).toList();
    }

    @Override
    public List<HotelDocument> compoundMatchByClient(Integer pageNum, Integer pageSize) {
        BoolQuery.Builder bool = new BoolQuery.Builder();
        bool.must(m -> m.term(t -> t.field("city").value("上海")));
        bool.should(s -> s.term(t -> t.field("brand").value("皇冠假日")));
        bool.should(s -> s.term(t -> t.field("brand").value("华美达")));
        bool.minimumShouldMatch("1");
        bool.mustNot(mn -> mn.range(r -> r.field("price").lte(JsonData.of(500))));
        bool.filter(f -> f.range(r -> r.field("score").gte(JsonData.of(45))));
        try {
            SearchResponse<HotelDocument> searchResponse = elasticsearchClient.search(s -> s.index("hotel").query(q -> q.bool(bool.build())), HotelDocument.class);
            return searchResponse.hits().hits().stream().map(Hit::source).toList();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<HotelDocument> matchHighLight(String keyword) {
        // 1. 构建查询条件（match 查询 all 字段）
        NativeQuery query = NativeQuery.builder().withQuery(q -> q.match(qm -> qm.field("all").query(keyword))).build();

        // 2. 构建高亮参数
        HighlightFieldParameters fieldParams = HighlightFieldParameters.builder()
                .withPreTags("<em>")           // 高亮前缀
                .withPostTags("</em>")         // 高亮后缀
                .withNumberOfFragments(0)      // 返回完整字段（0 -> whole field）
                .withRequireFieldMatch(false)  // 重要：query 在 all 上，仍希望 name/brand/business 返回高亮
                .build();

        // 3 为要回填的字段建 HighlightField（也可以把 "all" 加进去）
        HighlightField hfName = new HighlightField("name", fieldParams);
        HighlightField hfBrand = new HighlightField("brand", fieldParams);

        // 4) 组装 Highlight -> HighlightQuery 并绑定到 NativeQuery
        Highlight highlight = new Highlight(List.of(hfName, hfBrand));
        HighlightQuery highlightQuery = new HighlightQuery(highlight, HotelDocument.class);
        query.setHighlightQuery(highlightQuery);

        // 3. 执行查询
        SearchHits<HotelDocument> hits = esOperations.search(query, HotelDocument.class);

        // 4. 遍历结果，把高亮内容映射回对象
        List<HotelDocument> list = new ArrayList<>();
        for (SearchHit<HotelDocument> hit : hits) {
            HotelDocument hotel = hit.getContent();
            Map<String, List<String>> highlightMap = hit.getHighlightFields();
            if (highlightMap.containsKey("name")) {
                hotel.setName(String.join("", highlightMap.get("name")));
            }
            if (highlightMap.containsKey("brand")) {
                hotel.setBrand(String.join("", highlightMap.get("brand")));
            }
            list.add(hotel);
        }
        return list;
    }

    @Override
    public EmotionPage<HotelDocument> listByCondition(SearchDTO dto) {

        String searchVal = dto.getSearchVal();
        Integer pageNum = dto.getPageNum();
        Integer pageSize = dto.getPageSize();
        String city = dto.getCity();
        String starName = dto.getStarName();
        Integer priceType = dto.getPriceType();
        String brand = dto.getBrand();
        String sortField = dto.getSortField();

        PageRequest pageable = PageRequest.of((pageNum - 1) * pageSize, pageSize);

        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> {
                                    // 若为空则直接按filter做筛选
                                    if (StrUtil.isNotBlank(searchVal)) {
                                        // 必须匹配的条件
                                        b.must(m -> m.match(mt -> mt.field("all").query(searchVal)));
                                    }
                                    // 过滤城市，keyword精确匹配
                                    if (StrUtil.isNotBlank(city)) {
                                        b.filter(bf -> bf.term(t -> t.field("city").value(city)));
                                    }
                                    // 过滤星级，keyword精确匹配
                                    if (StrUtil.isNotBlank(starName)) {
                                        b.filter(bf -> bf.term(t -> t.field("starName").value(starName)));
                                    }
                                    // 过滤品牌，keyword精确匹配
                                    if (StrUtil.isNotBlank(brand)) {
                                        b.filter(bf -> bf.term(t -> t.field("brand").value(brand)));
                                    }
                                    // 价格过滤
                                    if (priceType != null) {
                                        switch (priceType) {
                                            case 1:
                                                b.filter(f -> f.range(r -> r.field("price").lt(JsonData.of(100))));
                                                break;
                                            case 2:
                                                b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(100)).lt(JsonData.of(300))));
                                                break;
                                            case 3:
                                                b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(300)).lt(JsonData.of(600))));
                                                break;
                                            case 4:
                                                b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(600)).lt(JsonData.of(1500))));
                                                break;
                                            default:
                                                b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(1500))));
                                        }
                                    }
                                    return b;
                                }
                        )
                )
                .withPageable(pageable)
                .build();


        HighlightFieldParameters highlightFieldParameters = HighlightFieldParameters.builder()
                .withPreTags("<em>")
                .withPostTags("</em>")
                .withFragmentOffset(0)
                .withRequireFieldMatch(false)
                .build();
        HighlightField nameHf = new HighlightField("name", highlightFieldParameters); // 只处理name
        Highlight highlight = new Highlight(List.of(nameHf));
        HighlightQuery highlightQuery = new HighlightQuery(highlight, HotelDocument.class);
        nativeQuery.setHighlightQuery(highlightQuery);
        if (StrUtil.isNotBlank(sortField)) {
            nativeQuery.setSort(Sort.by(Sort.Order.asc(sortField)));
        }
        SearchHits<HotelDocument> searchHits = esOperations.search(nativeQuery, HotelDocument.class);
        List<HotelDocument> list = new ArrayList<>();
        for (SearchHit<HotelDocument> hit : searchHits) {
            Map<String, List<String>> highlightMap = hit.getHighlightFields();
            HotelDocument hotelDocument = hit.getContent();
            if (highlightMap.containsKey("name")) {
                hotelDocument.setName(String.join("", highlightMap.get("name")));
            }
            list.add(hotelDocument);
        }
        EmotionPage<HotelDocument> result = new EmotionPage<>();
        result.setTotal(searchHits.getTotalHits());
        result.setRecords(list);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }

    @Override
    public EmotionPage<HotelDocument> listByConditionByClient(SearchDTO dto) {
        String searchVal = dto.getSearchVal();
        Integer pageNum = dto.getPageNum();
        Integer pageSize = dto.getPageSize();
        String city = dto.getCity();
        String starName = dto.getStarName();
        Integer priceType = dto.getPriceType();
        String brand = dto.getBrand();
        String sortField = dto.getSortField();

        BoolQuery.Builder bool = new BoolQuery.Builder();
        if (StrUtil.isNotBlank(searchVal)) {
            bool.must(m -> m.match(mm -> mm.field("all").query(searchVal)));
        }
        if (StrUtil.isNotBlank(city)) {
            bool.must(m -> m.term(t -> t.field("city").value(city)));
        }
        if (StrUtil.isNotBlank(starName)) {
            bool.must(m -> m.term(t -> t.field("starName").value(starName)));
        }
        if (StrUtil.isNotBlank(brand)) {
            bool.must(m -> m.term(t -> t.field("brand").value(brand)));
        }
        if (Objects.nonNull(priceType)) {
            switch (priceType) {
                case 1:
                    bool.filter(f -> f.range(r -> r.field("price").lt(JsonData.of(100))));
                    break;
                case 2:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(100)).lt(JsonData.of(300))));
                    break;
                case 3:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(300)).lt(JsonData.of(600))));
                    break;
                case 4:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(600)).lt(JsonData.of(1500))));
                    break;
                default:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(1500))));
            }
        }
        co.elastic.clients.elasticsearch.core.search.Highlight nameHl = co.elastic.clients.elasticsearch.core.search.Highlight.of(h -> h.fields("name", hf -> hf
                .preTags("<em>")
                .postTags("</em>")
                .requireFieldMatch(false)
        ));
        SearchRequest.Builder searchRequest = new SearchRequest.Builder();
        searchRequest.index("hotel")
                .query(q -> q.bool(bool.build()))
                .highlight(nameHl)
                .from(pageNum - 1)
                .size(pageSize)
                .trackTotalHits(h -> h.enabled(true));
        if (StrUtil.isNotBlank(sortField)) {
            if (Set.of("price", "starName").contains(sortField)) {
                searchRequest.sort(s -> s.field(f -> f.field(sortField).order(SortOrder.Asc)));
            }
        }

        try {
            SearchResponse<JsonData> resp = elasticsearchClient.search(searchRequest.build(), JsonData.class);
            System.out.println(resp.toString());
            SearchResponse<HotelDocument> searchResponse = elasticsearchClient
                    .search(searchRequest.build(), HotelDocument.class);
            List<HotelDocument> docList = new ArrayList<>();
            for (Hit<HotelDocument> hit : searchResponse.hits().hits()) {
                Map<String, List<String>> highlight = hit.highlight();
                HotelDocument hotelDocument = hit.source();
                if (hotelDocument == null) continue;
                if (highlight.containsKey("name")) {
                    hotelDocument.setName(String.join("", highlight.get("name")));
                }
                docList.add(hotelDocument);
            }
            EmotionPage<HotelDocument> result = new EmotionPage<>();
            result.setTotal(searchResponse.hits().total() != null ? searchResponse.hits().total().value() : docList.size());
            result.setRecords(docList);
            result.setPageNum(pageNum);
            result.setPageSize(pageSize);
            return result;
        } catch (IOException e) {
            throw new RestException(e.getMessage());
        }
    }

    @Override
    public EmotionPage<HotelVO> nearlyHotel(Integer pageNum, Integer pageSize, String searchVal, String location, String sortField) {
        PageRequest pageable = PageRequest.of(pageNum - 1, pageSize);

        double[] coords = parseLocation(location);


        NativeQueryBuilder queryBuilder = NativeQuery.builder()
                .withQuery(m -> m.bool(b -> {
                            if (StrUtil.isNotBlank(searchVal)) {
                                b.must(bm -> bm.match(bmm -> bmm.field("all").query(searchVal)));
                            }
                            if (coords != null) {
                                double lat = coords[0];
                                double lon = coords[1];
                                b.filter(f -> f.geoDistance(g ->
                                        g.field("location")
                                                .distance("10km")
                                                .location(l -> l.latlon(ll -> ll.lat(lat).lon(lon)))
                                ));
                            }
                            return b;
                        })
                ).withPageable(pageable).withTrackTotalHits(true);

        if (coords != null) {
            double lat = coords[0];
            double lon = coords[1];
            queryBuilder.withSort(s -> s.geoDistance(g -> g.field("location")
                    .location(l -> l.latlon(ll -> ll.lat(lat).lon(lon)))
                    .order(SortOrder.Asc)
                    .unit(DistanceUnit.Kilometers)
                    .ignoreUnmapped(true)));
        }

        if (StrUtil.isNotBlank(sortField)) {
            //query.setSort(Sort.by(Sort.Order.asc(sortField)));  这样会顶掉之前的距离排序
            queryBuilder.withSort(s -> s.field(f -> f.field(sortField).order(SortOrder.Asc)));
        }

        NativeQuery query = queryBuilder.build();
        System.out.println("dsl：" + Objects.requireNonNull(query.getQuery()));
        System.out.println("sort:" + query.getSortOptions());
        SearchHits<HotelDocument> searchHits = esOperations.search(query, HotelDocument.class);
        List<HotelVO> voList = searchHits.stream().map(hit -> {
            HotelVO vo = new HotelVO();
            HotelDocument content = hit.getContent();
            BeanUtils.copyProperties(content, vo);
            // 距离显示
            List<Object> sortValues = hit.getSortValues();
            if (!sortValues.isEmpty()) {
                vo.setDistance(sortValues.get(0));
            }
            return vo;
        }).toList();
        EmotionPage<HotelVO> result = new EmotionPage<>();
        result.setTotal(searchHits.getTotalHits());
        result.setRecords(voList);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }

    @Override
    public EmotionPage<HotelVO> listWithScore(SearchDTO dto) {

        String searchVal = dto.getSearchVal();
        Integer pageNum = dto.getPageNum();
        Integer pageSize = dto.getPageSize();
        PageRequest pageable = PageRequest.of(pageNum - 1, pageSize);
        String city = dto.getCity();
        String starName = dto.getStarName();
        Integer priceType = dto.getPriceType();
        String brand = dto.getBrand();
        String sortField = dto.getSortField();

        NativeQueryBuilder queryBuilder = NativeQuery.builder();
        // 处理基础的复合查询，包括处理排序
        queryBuilder.withPageable(pageable)
                .withQuery(q -> q.functionScore(fs -> fs.query(fsq -> fsq.bool(
                                        b -> {
                                            if (StrUtil.isNotBlank(searchVal)) {
                                                b.must(m -> m.match(mm -> mm.field("all").query(searchVal)));
                                            }

                                            if (StrUtil.isNotBlank(city)) {
                                                b.must(m -> m.term(mm -> mm.field("city").value(city)));
                                            }

                                            if (StrUtil.isNotBlank(starName)) {
                                                b.must(m -> m.term(mm -> mm.field("starName").value(starName)));
                                            }

                                            if (StrUtil.isNotBlank(brand)) {
                                                b.must(m -> m.term(mm -> mm.field("brand").value(brand)));
                                            }

                                            if (Objects.nonNull(priceType)) {
                                                switch (priceType) {
                                                    case 1:
                                                        b.filter(f -> f.range(r -> r.field("price").lt(JsonData.of(100))));
                                                        break;
                                                    case 2:
                                                        b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(100)).lt(JsonData.of(300))));
                                                        break;
                                                    case 3:
                                                        b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(300)).lt(JsonData.of(600))));
                                                        break;
                                                    case 4:
                                                        b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(600)).lt(JsonData.of(1500))));
                                                        break;
                                                    default:
                                                        b.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(1500))));
                                                }
                                            }
                                            return b;
                                        }))
                                .functions(f -> f.filter(ff -> ff.term(t -> t.field("isAD").value(true))) // 过滤
                                        .weight(10.00)) // 加权
                                .boostMode(FunctionBoostMode.Sum)
                                .scoreMode(FunctionScoreMode.Sum)
                        )
                ).withSort(s -> s.field(f -> f.field("_score").order(SortOrder.Desc))); //基于文档的自带的_score分数排序
        if (StrUtil.isNotBlank(sortField)) {
            queryBuilder.withSort(s -> s.field(f -> f.field(sortField).order(SortOrder.Asc))); //基于可选字段排序
        }
        NativeQuery query = queryBuilder.build();
        SearchHits<HotelDocument> hits = esOperations.search(query, HotelDocument.class);
        List<HotelVO> voList = hits.stream().map(hit -> {
            HotelVO vo = new HotelVO();
            BeanUtils.copyProperties(hit.getContent(), vo);
            return vo;
        }).toList();
        EmotionPage<HotelVO> result = new EmotionPage<>();
        result.setTotal(hits.getTotalHits());
        result.setRecords(voList);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }

    @Override
    public void bucket() {
        SearchResponse<HotelDocument> resp;
        try {
            resp = elasticsearchClient.search(s -> s
                            .index("hotel")
                            .size(0)
                            .query(q -> q.term(t -> t.field("isAD").value(true)))
                            .aggregations("brandAgg", a -> a.terms(t -> t.field("brand").size(10))),
                    HotelDocument.class
            );
            Aggregate brandAgg = resp.aggregations().get("brandAgg");
            StringTermsAggregate strTerms = brandAgg.sterms();
            List<StringTermsBucket> buckets = strTerms.buckets().array();
            for (StringTermsBucket bucket : buckets) {
                System.out.println(">>>>>>>" + bucket.key().stringValue());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public HotelFacetVO getFilterConditions(SearchDTO dto) {
        String searchVal = dto.getSearchVal();
        Integer priceType = dto.getPriceType();
        BoolQuery.Builder bool = QueryBuilders.bool();
        if (StrUtil.isNotBlank(searchVal)) {
            bool.must(f -> f.match(m -> m.field("all").query(searchVal)));
        }
        if (Objects.nonNull(priceType)) {
            switch (priceType) {
                case 1:
                    bool.filter(f -> f.range(r -> r.field("price").lt(JsonData.of(100))));
                    break;
                case 2:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(100)).lt(JsonData.of(300))));
                    break;
                case 3:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(300)).lt(JsonData.of(600))));
                    break;
                case 4:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(600)).lt(JsonData.of(1500))));
                    break;
                default:
                    bool.filter(f -> f.range(r -> r.field("price").gte(JsonData.of(1500))));
            }
        }

        SearchRequest.Builder sb = new SearchRequest.Builder();
        sb.aggregations("cityAgg", a -> a.terms(t -> t.field("city").size(10))
                .aggregations("score_stats", sa -> sa.stats(f -> f.field("score")))
        ).aggregations("brandAgg", a -> a.terms(t -> t.field("brand").size(10))
                .aggregations("score_stats", sa -> sa.stats(f -> f.field("score")))
        ).aggregations("starNameAgg", a -> a.terms(t -> t.field("starName").size(10))
                .aggregations("score_stats", sa -> sa.stats(f -> f.field("score")))
        ).size(0);

        try {
            SearchResponse<HotelDocument> searchResponse = elasticsearchClient.search(sb.query(q -> q.bool(bool.build())).build(), HotelDocument.class);
            Map<String, Aggregate> aggregations = searchResponse.aggregations();
            HotelFacetVO vo = new HotelFacetVO();

            Aggregate cityAgg = aggregations.get("cityAgg");
            List<StringTermsBucket> cityBuckets = cityAgg.sterms().buckets().array();
            cityBuckets.stream().sorted(Comparator.comparingDouble(bucket ->
                    bucket.aggregations().get("score_stats").stats().avg()
            )).forEach(bucket -> vo.getCities().add(bucket.key().stringValue()));


            Aggregate brandAgg = aggregations.get("brandAgg");
            List<StringTermsBucket> brandBuckets = brandAgg.sterms().buckets().array();
            brandBuckets.stream().sorted(Comparator.comparingDouble(bucket ->
                    bucket.aggregations().get("score_stats").stats().avg()
            )).forEach(bucket -> vo.getBrands().add(bucket.key().stringValue()));


            Aggregate starNameAgg = aggregations.get("starNameAgg");
            List<StringTermsBucket> starNameBuckets = starNameAgg.sterms().buckets().array();
            starNameBuckets.stream().sorted(Comparator.comparingDouble(bucket ->
                    bucket.aggregations().get("score_stats").stats().avg()
            )).forEach(bucket -> vo.getStarNames().add(bucket.key().stringValue()));

            return vo;
        } catch (IOException e) {
            throw new RestException(e.getMessage());
        }
    }

    @Override
    public List<String> getSuggestions(String key) {
        if (StrUtil.isBlank(key)) return List.of();
        SearchRequest searchRequest = SearchRequest.of(s -> s.index("hotel")
                .size(0)
                .suggest(sg -> sg.suggesters("hotel_suggestion", st -> st
                                .text(key)
                                .completion(c -> c
                                        .field("suggestions")
                                        .skipDuplicates(true)
                                        .size(10)
                                )
                        )
                )
        );
        try {
            SearchResponse<Void> searchResponse = elasticsearchClient.search(searchRequest, Void.class);
            List<Suggestion<Void>> suggestions = searchResponse.suggest().get("hotel_suggestion");
            if (suggestions == null || suggestions.isEmpty()) return List.of();
            List<String> res = new ArrayList<>();
            for (Suggestion<Void> suggestion : suggestions) {
                if (suggestion.completion() == null) continue;
                List<CompletionSuggestOption<Void>> options = suggestion.completion().options();
                if (options != null) {
                    options.forEach(opt -> res.add(opt.text()));
                }
            }
            return res;
        } catch (IOException e) {
            throw new RestException(e.getMessage());
        }
    }


    private List<HotelDocument> getHotelDocuments() {
        List<Hotel> hotelList = baseMapper.selectList(null);
        return hotelList.stream().map(hotel -> {
            HotelDocument hotelDoc = new HotelDocument();
            BeanUtils.copyProperties(hotel, hotelDoc);
            hotelDoc.setId(hotel.getId().toString());
            hotelDoc.setLocation(new GeoPoint(Double.parseDouble(hotel.getLatitude()), Double.parseDouble(hotel.getLongitude())));
            hotelDoc.getSuggestions().addAll(List.of(hotel.getBrand(), hotel.getBusiness()));
            return hotelDoc;
        }).toList();
    }

    private double[] parseLocation(String location) {
        // 判空
        if (StrUtil.isBlank(location)) {
            return null;
        }
        // 拆分
        String[] parts = location.split(",");
        if (parts.length != 2) {
            return null; // 不是 "lat,lon" 这种格式
        }
        try {
            double lat = Double.parseDouble(parts[0].trim()); // 纬度
            double lon = Double.parseDouble(parts[1].trim()); // 经度

            // 合法范围校验
            if (Double.isNaN(lat) || Double.isNaN(lon)) return null;
            if (lat < -90 || lat > 90) return null;
            if (lon < -180 || lon > 180) return null;

            return new double[]{lat, lon};
        } catch (NumberFormatException e) {
            return null; // 非数字
        }
    }
}
