package com.emotion.service.impl;

import cn.hutool.core.util.StrUtil;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregate;
import co.elastic.clients.elasticsearch._types.aggregations.LongTermsBucket;
import co.elastic.clients.elasticsearch._types.aggregations.*;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Highlight;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import com.emotion.context.UserContext;
import com.emotion.domain.document.RecordDocument;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.support.RecordPayload;
import com.emotion.domain.vo.RecordVO;
import com.emotion.domain.vo.StatsVO;
import com.emotion.domain.vo.TrendVO;
import com.emotion.domain.vo.HotSearchVO;
import com.emotion.enums.PrimaryEmotionEnum;
import com.emotion.exception.RestException;
import com.emotion.page.EmotionPage;
import com.emotion.service.ElasticSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;


import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.emotion.constants.RedisConstant.*;

@RequiredArgsConstructor
@Slf4j
@Service
public class ElasticServiceImpl implements ElasticSearchService {

    private final ElasticsearchTemplate esOptions;

    private final ElasticsearchClient esClient;

    private final StringRedisTemplate stringRedisTemplate;

/*
    @PostConstruct
    public void initIndex() {
        IndexOperations indexOps = esTemplate.indexOps(RecordDocument.class);
        if (!indexOps.exists()) {
            indexOps.create();
            indexOps.putMapping(indexOps.createMapping(RecordDocument.class));
            log.info("已自动创建ES索引user_record");
        }
    }
 */

    public void upsertRecord(RecordDocument doc) {
        esOptions.save(doc); // _id = recordId,天然幂等
    }

    public void deleteRecord(String recordId) {
        esOptions.delete(recordId, RecordDocument.class);
    }

    public void syncRecordToES(RecordPayload payload, String recordId, String topicName) {
        IndexOperations indexOps = esOptions.indexOps(RecordDocument.class);
        if (!indexOps.exists()) {
            indexOps.create();
            indexOps.putMapping(indexOps.createMapping(RecordDocument.class));
            log.info("已自动创建ES索引user_record");
        }
        try {
            UserSimpleRef userSimpleRef = payload.getUserSimpleRef();
            if (topicName.equals("CREATED_RECORD")) {
                RecordDocument doc = new RecordDocument();
                doc.setRecordId(recordId);
                doc.setUserSimpleRef(userSimpleRef);
                doc.setScore(payload.getScore());
                doc.setContent(payload.getContent());
                doc.setEmotionType(payload.getEmotionType());
                LocalDateTime createdAt = payload.getCreatedAt();
                doc.setCreateAt(toInstant(createdAt).toEpochMilli());
                upsertRecord(doc);
            } else {
                deleteRecord(recordId);
            }
            log.info("记录:{}同步完成，同步状态:{}", recordId, topicName);
        } catch (Exception e) {
            log.error("记录{}同步失败", recordId, e);
        }
    }

    @Override
    public EmotionPage<RecordVO> getContent(String searchVal, Integer pageNum, Integer pageSize) {
        if (StrUtil.isBlank(searchVal)) {
            throw new RestException("搜索内容不能为空");
        }

        try {
            Highlight contentHighlight = Highlight.of(h -> h.fields("content", hf ->
                            hf.preTags("<em>")
                                    .postTags("</em>")
                                    .requireFieldMatch(false)
                    )
            );
            SearchResponse<RecordDocument> searchResponse = esClient.search(s -> s
                            .index("user_record")
                            .query(q -> q.match(m -> m.field("content").query(searchVal)))
                            .highlight(contentHighlight)
                            .from(pageNum - 1)
                            .size(pageSize)
                            .trackTotalHits(t -> t.enabled(true)),
                    RecordDocument.class);
            List<Hit<RecordDocument>> hits = searchResponse.hits().hits();
            if (hits == null || hits.isEmpty()) return new EmotionPage<>();
            List<RecordVO> records = new ArrayList<>();
            for (Hit<RecordDocument> hit : hits) {
                RecordDocument source = hit.source();
                RecordVO vo = new RecordVO();
                Map<String, List<String>> highlightMap = hit.highlight();
                if (source == null) continue;
                BeanUtils.copyProperties(source, vo);
                if (highlightMap != null && highlightMap.containsKey("content")) {
                    vo.setContent(String.join("", highlightMap.get("content")));
                }
                vo.setScore(source.getScore());
                vo.setCreateAt(LocalDateTime.ofInstant(Instant.ofEpochMilli(source.getCreateAt()), ZoneOffset.UTC));
                records.add(vo);
            }
            EmotionPage<RecordVO> result = new EmotionPage<>();
            result.setPageNum(pageNum);
            result.setPageSize(pageSize);
            result.setTotal(searchResponse.hits().total() == null ? records.size() : searchResponse.hits().total().value());
            result.setRecords(records);
            return result;

        } catch (IOException e) {
            System.out.println("查询ES失败,完整异常:");
            e.printStackTrace(); // 打印外层异常
            if (e.getCause() != null) {
                System.out.println("根本原因：");
                e.getCause().printStackTrace(); // 打印内层真正的反序列化错误
            }
            return null;
        }
    }

    @Override
    public List<StatsVO> getStatsEmotions() {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");
        List<StatsVO> res = new ArrayList<>();
        try {
            SearchRequest searchRequest = SearchRequest.of(f -> f.query(q -> q.term(t -> t.field("userSimpleRef.userId").value(userId)))
                    .aggregations("emotionAgg", a -> a.terms(s -> s.field("emotionType").size(7))
                            .aggregations("score_stats", ag -> ag.stats(s -> s.field("score"))))
                    .size(0));
            SearchResponse<RecordDocument> searchResponse = esClient.search(searchRequest, RecordDocument.class);
            Map<String, Aggregate> aggregateMap = searchResponse.aggregations();
            if (aggregateMap == null || aggregateMap.isEmpty()) return res;
            Aggregate emotionAgg = aggregateMap.get("emotionAgg");
            List<LongTermsBucket> buckets = emotionAgg.lterms().buckets().array();
            if (buckets == null || buckets.isEmpty()) return res;
            buckets.stream()
                    .sorted(Comparator.comparingDouble(bucket -> bucket.aggregations().get("score_stats").stats().avg()))
                    .forEach(bucket -> {
                        StatsVO statsVO = new StatsVO();
                        statsVO.setEmotionType(PrimaryEmotionEnum.getDesc((int) bucket.key()));
                        statsVO.setCount(bucket.aggregations().get("score_stats").stats().count());
                        res.add(statsVO);
                    });
            return res;
        } catch (IOException e) {
            throw new RestException(e.getMessage());
        }
    }

    private Instant toInstant(LocalDateTime time) {
        return time.atZone(ZoneOffset.UTC).toInstant();
    }


    @Override
    public EmotionPage<RecordVO> advancedSearch(String searchVal, Integer emotionType, LocalDateTime startTime,
                                                LocalDateTime endTime, Integer minScore, Integer maxScore,
                                                Integer pageNum, Integer pageSize) {
        try {
            SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder().index("user_record");
            BoolQuery.Builder boolQueryBuilder = new BoolQuery.Builder();

            // 添加搜索关键词条件
            if (StrUtil.isNotBlank(searchVal)) {
                boolQueryBuilder.must(m -> m.match(ma -> ma.field("content").query(searchVal)));
                recordSearchWord(searchVal);
            }

            // 添加情绪类型条件
            if (emotionType != null) {
                boolQueryBuilder.must(m -> m.term(t -> t.field("emotionType").value(emotionType)));
            }

            // 添加时间范围条件
            if (startTime != null && endTime != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("createAt")
                        .gte(JsonData.of(toInstant(startTime).toEpochMilli()))
                        .lte(JsonData.of(toInstant(endTime).toEpochMilli()))));
            } else if (startTime != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("createAt")
                        .gte(JsonData.of(toInstant(startTime).toEpochMilli()))));
            } else if (endTime != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("createAt")
                        .lte(JsonData.of(toInstant(endTime).toEpochMilli()))));
            }

            // 添加分数范围条件
            if (minScore != null && maxScore != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("score")
                        .gte(JsonData.of(minScore))
                        .lte(JsonData.of(maxScore))));
            } else if (minScore != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("score")
                        .gte(JsonData.of(minScore))));
            } else if (maxScore != null) {
                boolQueryBuilder.must(m -> m.range(r -> r.field("score")
                        .lte(JsonData.of(maxScore))));
            }

            // 设置查询条件
            searchRequestBuilder.query(q -> q.bool(boolQueryBuilder.build()));

            // 设置分页
            searchRequestBuilder.from((pageNum - 1) * pageSize).size(pageSize).trackTotalHits(t -> t.enabled(true));

            // 执行查询
            SearchResponse<RecordDocument> searchResponse = esClient.search(searchRequestBuilder.build(), RecordDocument.class);

            // 转换结果
            return convertToRecordVoPage(searchResponse, pageNum, pageSize);
        } catch (IOException e) {
            log.error("高级搜索失败", e);
            throw new RestException("高级搜索失败：" + e.getMessage());
        }
    }

    @Override
    public List<HotSearchVO> getHotSearchWords(String type, Integer limit) {
        List<String> range = stringRedisTemplate.opsForList().range(HOT_SEARCH_KEY_PREFIX, 0, 9);
        if (range == null || range.isEmpty()) return Collections.emptyList();
        List<HotSearchVO> res = new ArrayList<>();
        for (String s : range) {
            HotSearchVO vo = new HotSearchVO();
            String[] split = s.split(":");
            if (split.length != 2) {
                return Collections.emptyList();
            }
            String keyWord = split[0];
            vo.setKeyword(keyWord);
            String count = split[1];
            vo.setCount(Long.parseLong(count));
            res.add(vo);
        }
        return res;
    }

    private void recordSearchWord(String searchWord) {
        try {
            // 1. 记录搜索词到总搜索词中
            stringRedisTemplate.opsForHash().increment(SEARCH_WORD_COUNT_KEY, searchWord, 1);

            // 2.记录到当日搜索词计数中
            String todayKey = String.format(SEARCH_WORD_COUNT_KEY_DAILY, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")));
            stringRedisTemplate.opsForHash().increment(todayKey, searchWord, 1);

            // 3. 记录用户的搜索历史
            Long userId = UserContext.getUserId();
            if (userId != null) {
                String userHistoryKey = String.format(USER_SEARCH_HISTORY_KEY, userId);

                // 先移除已存在的相同搜索词
                stringRedisTemplate.opsForList().remove(userHistoryKey, 0, searchWord);
                // 将搜索词添加到列表头部
                stringRedisTemplate.opsForList().leftPush(userHistoryKey, searchWord);
                // 限制搜索历史长度为10
                stringRedisTemplate.opsForList().trim(userHistoryKey, 0, 9);
            }

        } catch (Exception e) {
            log.error("记录搜索词失败", e);
        }
    }

    @Override
    public List<TrendVO> getEmotionTrend(String timeRange, Integer emotionType) {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");

        try {
            // 计算时间范围
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = switch (timeRange) {
                case "MONTH" -> endTime.minusMonths(1);
                case "QUARTER" -> endTime.minusMonths(3);
                default -> endTime.minusWeeks(1);
            };

            // 构建查询
            SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder().index("user_record");
            BoolQuery.Builder boolQueryBuilder = new BoolQuery.Builder()
                    .must(m -> m.term(t -> t.field("userSimpleRef.userId").value(userId)))
                    .must(m -> m.range(r -> r.field("createAt")
                            .gte(JsonData.of(toInstant(startTime).toEpochMilli()))
                            .lte(JsonData.of(toInstant(endTime).toEpochMilli()))));

            // 添加情绪类型过滤
            if (emotionType != null) {
                boolQueryBuilder.must(m -> m.term(t -> t.field("emotionType").value(emotionType)));
            }

            searchRequestBuilder.query(q -> q.bool(boolQueryBuilder.build()));

            // 设置日期直方图聚合
            searchRequestBuilder.aggregations("dateAgg", a -> a.dateHistogram(dh -> dh
                            .field("createAt")
                            .calendarInterval(CalendarInterval.Day)
                            .minDocCount(0))
                    .aggregations("emotionTypeAgg", subAgg -> subAgg.terms(t -> t.field("emotionType").size(7)))
                    .aggregations("avgScoreAgg", subAgg -> subAgg.avg(avg -> avg.field("score")))
            );

            searchRequestBuilder.size(0);

            // 执行查询
            SearchResponse<RecordDocument> searchResponse = esClient.search(searchRequestBuilder.build(), RecordDocument.class);

            // 解析结果
            List<TrendVO> result = new ArrayList<>();
            Aggregate dateAgg = searchResponse.aggregations().get("dateAgg");
            if (dateAgg != null && dateAgg.dateHistogram() != null) {
                for (DateHistogramBucket bucket : dateAgg.dateHistogram().buckets().array()) {
                    TrendVO trendVO = new TrendVO();
                    LocalDateTime dateTime = Instant.ofEpochMilli(bucket.key()).atZone(ZoneId.systemDefault()).toLocalDateTime();
                    trendVO.setDate(dateTime.toString());
                    trendVO.setCount(bucket.docCount());

                    // 获取平均分数
                    if (bucket.aggregations() != null && bucket.aggregations().get("avgScoreAgg") != null) {
                        double avgScoreAgg = bucket.aggregations().get("avgScoreAgg").avg().value();
                        trendVO.setAvgScore(avgScoreAgg);
                    }

                    result.add(trendVO);
                }
            }

            return result;
        } catch (IOException e) {
            log.error("获取情绪趋势失败", e);
            throw new RestException("获取情绪趋势失败：" + e.getMessage());
        }
    }

    @Override
    public List<String> getSearchHistory(Integer limit) {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");

        String redisKey = String.format(USER_SEARCH_HISTORY_KEY, userId);
        return stringRedisTemplate.opsForList().range(redisKey, 0, limit - 1);
    }

    @Override
    public void clearSearchHistory() {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("当前用户未登录，请登录");

        String redisKey = String.format(USER_SEARCH_HISTORY_KEY, userId);
        stringRedisTemplate.delete(redisKey);
    }

    // 辅助方法：将ES搜索结果转换为RecordVO分页对象
    private EmotionPage<RecordVO> convertToRecordVoPage(SearchResponse<RecordDocument> searchResponse,
                                                        Integer pageNum, Integer pageSize) {
        List<Hit<RecordDocument>> hits = searchResponse.hits().hits();
        if (hits == null || hits.isEmpty()) return new EmotionPage<>();

        List<RecordVO> records = new ArrayList<>();
        for (Hit<RecordDocument> hit : hits) {
            RecordDocument source = hit.source();
            if (source == null) continue;

            RecordVO vo = new RecordVO();
            BeanUtils.copyProperties(source, vo);
            vo.setCreateAt(LocalDateTime.ofInstant(Instant.ofEpochMilli(source.getCreateAt()), ZoneOffset.UTC));
            records.add(vo);
        }

        EmotionPage<RecordVO> result = new EmotionPage<>();
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        result.setTotal(searchResponse.hits().total() == null ? records.size() : searchResponse.hits().total().value());
        result.setRecords(records);

        return result;
    }

}
