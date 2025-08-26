package com.emotion.service.impl;

import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.client.UserServiceFeignClient;
import com.emotion.context.UserContext;
import com.emotion.domain.entity.EmotionRecord;
import com.emotion.domain.ref.ReplyRef;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.*;
import com.emotion.exception.RestException;
import com.emotion.page.EmotionPage;
import com.emotion.query.QueryCondition;
import com.emotion.rest.RestResponse;
import com.emotion.service.EmotionRecordService;
import com.emotion.utils.IdUtil;
import com.github.pagehelper.PageHelper;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.Comment;
import com.emotion.mapper.CommentMapper;
import com.emotion.service.CommentService;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.emotion.constants.RedisConstant.COMMENT_LIKE_PREFIX;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final CommentMapper baseMapper;

    @Resource
    private EmotionRecordService emotionRecordService;

    @Resource
    private UserServiceFeignClient userServiceFeignClient;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional
    public CommentVO createComment(Long recordId, String content, Long rootId, Long parentId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("用户未登录");
        }

        if (recordId == null) {
            throw new RestException("记录ID不能为空");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RestException("评论内容不能为空");
        }
        if (content.length() > 500) {
            throw new RestException("评论内容不能超过500字");
        }

        //  查看当前记录是否存在
        EmotionRecord isExist = emotionRecordService.getById(recordId);
        if (isExist == null) {
            throw new RestException("当前记录不存在");
        }

        // 4、处理层级参数（区分以及回复和子回复）
        // 一级评论：parentId为0，rootId设为自身评论主键ID
        // 二级评论：parentId为当前所回复评论的主键ID，rootId始终为一级评论的主键ID
        boolean isRootComment = (parentId == null || parentId == 0L);
        Long finalRootId;
        Long finalParentId;
        if (isRootComment) {
            // 一级评论处理
            finalParentId = 0L;
            finalRootId = null; // 后续会设置为当前评论ID
        } else {
            // 子回复处理
            if (rootId == null) {
                throw new RestException("回复评论时，rootId不能为空");
            }
            // 校验父评论是否存在且可见
            Comment parentComment = baseMapper.selectById(parentId);
            if (parentComment == null || parentComment.getIsVisible() != 1) {
                throw new RestException("被回复的评论不存在或已删除");
            }
            // 校验rootId是否为有效的一级评论ID
            Comment rootComment = baseMapper.selectById(rootId);
            if (rootComment == null || rootComment.getParentId() != 0) {
                throw new RestException("rootId必须指向有效的一级评论");
            }
            finalParentId = parentId;
            finalRootId = rootId;
        }

        // 执行数据库插入
        Comment comment = new Comment();
        long commentId = IdUtil.snowflakeId();
        comment.setId(commentId);
        comment.setRecordId(recordId);
        comment.setUserId(userId);
        comment.setParentId(finalParentId);
        comment.setRootId(isRootComment ? commentId : finalRootId); // 一级评论rootId为自身ID
        comment.setLevel(isRootComment ? 1 : 2); // 1=一级评论，2=所有子回复
        comment.setContent(content);
        comment.setLikeCount(0);
        comment.setReplyCount(0);
        comment.setIsTop((byte) 0);
        comment.setIsVisible((byte) 1);
        comment.setReviewStatus((byte) 1);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        baseMapper.insert(comment);
        // 若当前评论为一级评论则当前记录评论数 + 1
        if (comment.getLevel() == 1) emotionRecordService.updateCommentCount(recordId);

        // 7. 更新父评论的回复数（子回复时）
        if (!isRootComment) {
            baseMapper.incrementReplyCount(finalParentId);
        }
        // 封装VO
        CommentVO vo = new CommentVO();
        vo.setCommentId(comment.getId());
        vo.setCreateAt(comment.getCreatedAt());
        vo.setRootId(comment.getRootId());
        vo.setParentId(comment.getParentId());
        vo.setContent(comment.getContent());
        vo.setLikeCount(comment.getLikeCount());
        Boolean hasLiked = checkHasLiked(commentId, userId);
        vo.setHasLiked(Boolean.TRUE.equals(hasLiked));

        // 远程调用user-service查看当前用户的个人信息
        RestResponse<Map<Long, UserSimpleRef>> infoResp = userServiceFeignClient.getSimpleInfo(List.of(userId));
        Map<Long, UserSimpleRef> data = infoResp.getData();
        if (!infoResp.isSuccess() || data == null) {
            throw new RestException("远程获取用户信息失败");
        }
        vo.setUserSimpleRef(data.getOrDefault(userId, new UserSimpleRef(userId)));

        return vo;
    }

    @Override
    public void deleteById(Long commentId) {
        Comment comment = baseMapper.selectById(commentId);
        comment.setIsVisible((byte) 0);
        baseMapper.updateById(comment);
    }

    @Override
    public EmotionPage<CommentDetailVO> commentDetail(Long recordId, QueryCondition qc) {

        PageHelper.startPage(qc.getPageNum(), qc.getPageSize());

        // 1、查询当前记录下所有的一级评论
        List<Comment> rootComments = baseMapper.findFirstLevelComment(recordId);
        if (rootComments.isEmpty()) return new EmotionPage<>();

        // 2、收集所有需要用到的评论ID（一级评论Id + 所有子回复ID）
        Set<Long> allCommentIds = rootComments.stream().map(Comment::getId).collect(Collectors.toSet());

        // 3、批量查询所有子回复
        // 当前记录下所有的一级评论Id
        List<Long> rootIds = rootComments.stream().map(Comment::getId).toList();
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(Comment::getRootId, rootIds)
                .ne(Comment::getParentId, 0)
                .eq(Comment::getIsVisible, 1)
                .orderByDesc(Comment::getCreatedAt);
        // 当前记录下所有一级评论的回复
        List<Comment> allReplies = baseMapper.selectList(queryWrapper);

        // 子回复的id也添加进入收集的评论ID中
        allReplies.forEach(reply -> allCommentIds.add(reply.getId()));

        // 4、批量查询所有相关用户的信息，减少远程调用
        HashSet<Long> userIds = new HashSet<>();
        // 将一级评论的用户Id放入set集合
        rootComments.forEach(comment -> userIds.add(comment.getUserId()));
        // 将所有子评论的用户id放入set集合
        allReplies.forEach(reply -> userIds.add(reply.getUserId()));

        // 远程调用用户服务，批量获取用户信息
        RestResponse<Map<Long, UserSimpleRef>> userMapResp = userServiceFeignClient.getSimpleInfo(new ArrayList<>(userIds));
        Map<Long, UserSimpleRef> userMap = userMapResp.getData();
        if (!userMapResp.isSuccess() || userMap == null) {
            throw new RestException("远程调用失败");
        }

        // 5、构建评论ID到评论对象的映射，方便快速查找父评论
        Map<Long, Comment> commentMap = new HashMap<>();
        rootComments.forEach(comment -> commentMap.put(comment.getId(), comment));
        allReplies.forEach(reply -> commentMap.put(reply.getId(), reply));

        // 6、组装一级评论的VO列表（包含多级回复如二级以及三级回复）
        List<CommentDetailVO> resultList = rootComments.stream().map(rootComment -> buildVO(rootComment, allReplies, commentMap, userMap)).toList();
        EmotionPage<CommentDetailVO> result = new EmotionPage<>();
        result.setRecords(resultList);
        result.setTotal(resultList.size());
        result.setPageNum(qc.getPageNum());
        result.setPageSize(qc.getPageSize());

        return result;
    }

    @Override
    public EmotionPage<RootCommentVO> getRootComments(Long recordId, Integer pageNum, Integer pageSize) {
        // 1.基础参数校验
        // 1.1 校验用户登录状态
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("请先登录再查看评论");
        }
        // 1.2校验记录Id非空
        if (recordId == null) {
            throw new RestException("记录Id不能为空");
        }
        // 1.3校验记录是否存在
        EmotionRecord isExist = emotionRecordService.getById(recordId);
        if (isExist == null) {
            throw new RestException("当前记录不存在或已删除");
        }

        // 2.分页查询一级评论
        // 2.1查询一级评论总条数
        long totalRootComments = baseMapper.countRootComments(recordId);
        // 2.2设置分页参数
        PageHelper.startPage(pageNum, pageSize);
        // 2.3 查询当前页的一级评论列表（按置顶点赞数和时间倒序）
        List<Comment> rootComments = baseMapper.selectRootCommentsByPage(recordId);

        // 3.构造分页结果
        EmotionPage<RootCommentVO> resultPage = new EmotionPage<>();
        resultPage.setPageNum(pageNum);
        resultPage.setPageSize(pageSize);
        resultPage.setTotal(totalRootComments);
        // 3.1若当前未有一级评论则直接返回结果
        if (rootComments.isEmpty()) {
            resultPage.setRecords(Collections.emptyList());
            return resultPage;
        }

        // 4.批量获取用户信息避免循环远程调用
        // 4.1获取一级评论发布者的用户Id
        Set<Long> rootUserIds = rootComments.stream().map(Comment::getUserId).collect(Collectors.toSet());
        RestResponse<Map<Long, UserSimpleRef>> rootUserResp = userServiceFeignClient.getSimpleInfo(new ArrayList<>(rootUserIds));
        if (!rootUserResp.isSuccess() || rootUserResp.getData() == null) {
            throw new RestException("获取评论用户信息失败，请稍后重试");
        }
        Map<Long, UserSimpleRef> rootUserMap = rootUserResp.getData();

        // 5.批量查询当前页一级评论的子回复（仅查询前两条预览，避免数据量过大）
        // 5.1 手机当前页所有一级评论的主键id（rootId即一级评论自身id）
        List<Long> rootCommentIds = rootComments.stream().map(Comment::getId).toList();
        // 5.2 查询这些一级评论下的子回复（level=2，按时间倒序，每个一级评论最多2条）
        List<Comment> replyPreviews = baseMapper.selectReplyPreviewsByRootIds(rootCommentIds, 2);
        if (replyPreviews == null) replyPreviews = Collections.emptyList();
        // 6.处理子回复的用户信息
        // 6.1 获取子回复发布者Id
        Set<Long> replyUserIds = replyPreviews.stream().map(Comment::getUserId).collect(Collectors.toSet());
        // 6.2收集被回复者用户信息（这里也许会包含一级评论者的信息，和子回复者的信息）
        Set<Long> parentCommentIds = replyPreviews.stream().map(Comment::getParentId).collect(Collectors.toSet());
        // 6.3 查询被回复的评论（可能是一级评论或其他子回复），获取它们的发布者ID
        List<Comment> parentComments;
        if (parentCommentIds.isEmpty()) {
            parentComments = Collections.emptyList();
        } else {
            parentComments = baseMapper.selectBatchIds(new ArrayList<>(parentCommentIds));
        }
        // 6.4 收集被回复者Id
        Set<Long> repliedUserIds = parentComments.stream().map(Comment::getUserId).collect(Collectors.toSet());
        // 6.5 合并所有需要查询的用户ID（回复者+被回复者），批量获取信息
        replyUserIds.addAll(repliedUserIds);
        RestResponse<Map<Long, UserSimpleRef>> allUserResp = userServiceFeignClient.getSimpleInfo(new ArrayList<>(replyUserIds));
        if (!allUserResp.isSuccess() || allUserResp.getData() == null) {
            throw new RestException("获取回复用户信息失败，请稍后重试");
        }
        Map<Long, UserSimpleRef> allUserMap = allUserResp.getData();
        // 6.6 构建「被回复评论ID → 被回复者信息」的映射（方便快速查询）
        Map<Long, UserSimpleRef> repliedUserMap = parentComments.stream().collect(Collectors.toMap(Comment::getId,
                        parentComment -> allUserMap.getOrDefault(parentComment.getUserId()
                                , new UserSimpleRef(parentComment.getUserId()))

                )
        );

        // 7.按rootId分组子回复（将子回复绑定到对应的一级评论）
        Map<Long, List<Comment>> replyGroupByRootId = replyPreviews.stream().collect(Collectors.groupingBy(Comment::getRootId));

        // 8.封装每个一级评论的VO对象(包含子回复的预览)
        List<RootCommentVO> resultList = rootComments.stream().map(rootComment -> {
            RootCommentVO rootVO = new RootCommentVO();
            Long rootId = rootComment.getId(); // 当前一级评论的ID

            // 8.1填充一级评论自身信息
            rootVO.setCommentId(rootId);
            rootVO.setContent(rootComment.getContent());
            rootVO.setLikeCount((long) rootComment.getLikeCount());
            rootVO.setCreatedAt(rootComment.getCreatedAt());
            // 设置发布者信息（兜底：用户信息不存在时用默认对象）
            rootVO.setUser(rootUserMap.getOrDefault(
                    rootComment.getUserId(),
                    new UserSimpleRef(rootComment.getUserId())
            ));
            rootVO.setIsTop(rootComment.getIsTop() == 1); // 是否置顶
            Boolean hasLiked = checkHasLiked(rootId, userId);
            rootVO.setHasLiked(BooleanUtil.isTrue(hasLiked));

            // 8.2 处理子回复相关信息
            // 8.2.1 获取当前一级评论下的子回复列表（默认空列表，避免null）
            List<Comment> currentRootReplies = replyGroupByRootId.getOrDefault(rootId, Collections.emptyList());

            // 8.2.2 子回复总数
            rootVO.setTotalReplyCount((long) rootComment.getReplyCount());

            // 8.2.3 组装子回复预览VO（转换为ReplyVO）
            List<ReplyVO> replyVOList = currentRootReplies.stream().map(reply -> {
                ReplyVO replyVO = new ReplyVO();
                replyVO.setReplyId(reply.getId());
                replyVO.setContent(reply.getContent());
                replyVO.setCreatedAt(reply.getCreatedAt());
                replyVO.setLikeCount(reply.getLikeCount());
                replyVO.setParentId(reply.getParentId()); // 被回复的评论ID
                // 当前回复的发布者
                replyVO.setReplier(allUserMap.getOrDefault(reply.getUserId(), new UserSimpleRef(reply.getUserId())));
                // 被回复者信息
                replyVO.setRepliedUser(repliedUserMap.getOrDefault(
                        reply.getParentId(), new UserSimpleRef() // 兜底：被回复者信息不存在时用空对象
                ));
                return replyVO;
            }).toList();
            rootVO.setReplyPreviews(replyVOList);

            // 8.2.4 判断是否有更多子回复（总回复数 > 预览数）
            rootVO.setHasMoreReply(rootComment.getReplyCount() > replyVOList.size());
            return rootVO;
        }).toList();
        resultPage.setRecords(resultList);

        return resultPage;
    }

    @Override
    public EmotionPage<ReplyVO> getRepliesByRootId(Long rootId, Integer pageNum, Integer pageSize) {
        // 1.基础校验
        // 1.1 用户登录校验
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RestException("用户未登录，请登录");
        }
        if (rootId == null) {
            throw new RestException("一级评论ID（rootId）不能为空");
        }

        // 1.2 校验当前父评论是否已经删除
        // 校验rootId是否为有效的一级评论ID
        Comment rootComment = baseMapper.selectById(rootId);
        if (rootComment == null || rootComment.getLevel() != 1 || rootComment.getIsVisible() != 1) {
            throw new RestException("该一级评论不存在或已被删除");
        }

        // 3. 分页查询子回复（level=2，rootId=当前一级评论ID）
        // 3.1 计算总条数（用于分页）
        long totalReplies = baseMapper.countRepliesByRootId(rootId);
        EmotionPage<ReplyVO> emotionPage = new EmotionPage<>();
        emotionPage.setPageNum(pageNum);
        emotionPage.setPageSize(pageSize);
        if (totalReplies == 0) {
            // 无数据时直接返回空分页
            emotionPage.setTotal(0);
            emotionPage.setRecords(Collections.emptyList());
            return emotionPage;
        }

        // 4.开启分页
        PageHelper.startPage(pageNum, pageSize);
        // 4.1根据rootId查询当前一级评论下的子回复，按照分页参数按需加载
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getRootId, rootId)
                .ne(Comment::getParentId, 0L)
                .eq(Comment::getIsVisible, 1)
                .eq(Comment::getLevel, 2)
                .eq(Comment::getReviewStatus, 1)
                .orderByDesc(Comment::getLikeCount)
                .orderByDesc(Comment::getCreatedAt);
        List<Comment> replies = baseMapper.selectList(queryWrapper);
        // 4.2收集回复者ID（所有子回复的发布者）
        Set<Long> replyUserIds = replies.stream().map(Comment::getUserId).collect(Collectors.toSet());

        // 4.3获取被回复者的评论信息
        List<Long> parentIds = replies.stream().map(Comment::getParentId).toList();
        List<Comment> parentComments = baseMapper.selectBatchIds(parentIds);
        // 4.4 收集被回复者ID（被回复评论的发布者）
        Set<Long> repliedUserIds = parentComments.stream().map(Comment::getUserId).collect(Collectors.toSet());
        replyUserIds.addAll(repliedUserIds);

        // 5 开启远程调用获取用户信息
        RestResponse<Map<Long, UserSimpleRef>> userInfoResp = userServiceFeignClient.getSimpleInfo(new ArrayList<>(replyUserIds));
        if (!userInfoResp.isSuccess() || userInfoResp.getData() == null) {
            throw new RestException("远程获取用户信息失败");
        }
        Map<Long, UserSimpleRef> userMap = userInfoResp.getData();

        // 5.1构建“被回复评论ID→被回复者信息”的映射（方便快速查询）
        Map<Long, UserSimpleRef> repliedUserMap = parentComments.stream().collect(Collectors.toMap(Comment::getId,
                comment -> userMap.getOrDefault(comment.getUserId(), new UserSimpleRef(comment.getUserId()))
        ));

        List<ReplyVO> replyVOList = replies.stream().map(reply -> {
            ReplyVO replyVO = new ReplyVO();
            replyVO.setReplyId(reply.getId());
            replyVO.setParentId(reply.getParentId());
            replyVO.setContent(reply.getContent());
            replyVO.setLikeCount(reply.getLikeCount());
            replyVO.setCreatedAt(reply.getCreatedAt());
            // 当前回复者的信息
            replyVO.setReplier(userMap.getOrDefault(reply.getUserId(), new UserSimpleRef(reply.getUserId())));
            // 当前被回复者的信息
            replyVO.setRepliedUser(repliedUserMap.getOrDefault(reply.getParentId(), new UserSimpleRef()));
            Boolean hasLiked = checkHasLiked(reply.getId(), userId);
            replyVO.setHasLiked(hasLiked);

            return replyVO;
        }).toList();

        emotionPage.setTotal(totalReplies); // 子回复总条数
        emotionPage.setRecords(replyVOList); // 当前页的子回复列表

        return emotionPage;
    }

    private CommentDetailVO buildVO(Comment rootComment,
                                    List<Comment> allReplies,
                                    Map<Long, Comment> commentMap,
                                    Map<Long, UserSimpleRef> userMap
    ) {
        CommentDetailVO vo = new CommentDetailVO();

        // 1、填充1级评论基本信息
        vo.setCommentId(rootComment.getId());
        vo.setContent(rootComment.getContent());
        vo.setLikeCount(rootComment.getLikeCount());
        vo.setIsTop(rootComment.getIsTop());
        vo.setRootId(rootComment.getRootId());
        vo.setParentId(rootComment.getParentId());
        vo.setCreatedAt(rootComment.getCreatedAt());

        // 2、设置当前一级评论用户的信息
        vo.setUserSimpleRef(userMap.getOrDefault(
                rootComment.getUserId(),
                new UserSimpleRef(rootComment.getUserId(), "未知用户", "/default-avatar.png")
        ));

        // 3、筛选当前一级评论的二级回复
        List<Comment> secondLevelReplies = allReplies.stream().filter(reply -> Objects.equals(reply.getParentId(), rootComment.getId())).toList();
        //设置二级回复总数
        int totalReplyCount = countAllReplies(rootComment.getId(), allReplies);
        vo.setReplyCount(totalReplyCount);

        // 4、为每个二级回复构建ReplyRef
        List<ReplyRef> replyRefs = secondLevelReplies.stream().map(secondReply -> buildReplyRef(secondReply, allReplies, commentMap, userMap)).toList();
        vo.setReplyRefs(replyRefs);
        return vo;
    }

    private ReplyRef buildReplyRef(Comment currentReply, // 当前回复（可能是二级或三级）
                                   List<Comment> allReplies, // 所有子回复
                                   Map<Long, Comment> commentMap,// 所有评论的ID映射
                                   Map<Long, UserSimpleRef> userMap) // 所有用户的ID映射)
    {
        ReplyRef replyRef = new ReplyRef();
        // 1. 填充当前回复的基本信息
        replyRef.setCommentId(currentReply.getId());
        replyRef.setContent(currentReply.getContent());
        replyRef.setParentId(currentReply.getParentId());
        replyRef.setRootId(currentReply.getRootId());
        replyRef.setLikeCount(currentReply.getLikeCount());
        replyRef.setCreatedAt(currentReply.getCreatedAt());

        // 2. 设置回复者信息
        replyRef.setUserSimpleRef(userMap.getOrDefault(
                currentReply.getUserId(),
                new UserSimpleRef(currentReply.getUserId(), "未知用户", "/default-avatar.png")
        ));

        // 3. 筛选当前回复的子回复（三级回复，parent_id = 当前回复ID）
        List<Comment> thirdLevelReplies = allReplies.stream()
                .filter(reply -> Objects.equals(reply.getParentId(), currentReply.getId()))
                .toList();

        // 4. 递归处理三级回复（如果有）
        if (!thirdLevelReplies.isEmpty()) {
            List<ReplyRef> childReplies = thirdLevelReplies.stream()
                    .map(thirdReply -> buildReplyRef(thirdReply, allReplies, commentMap, userMap))
                    .collect(Collectors.toList());
            replyRef.setChildReplies(childReplies);
        }

        return replyRef;
    }

    private int countAllReplies(Long parentId, List<Comment> allReplies) {
        // 1. 先统计直接子回复（下一级）的数量
        List<Comment> directReplies = allReplies.stream()
                .filter(reply -> Objects.equals(reply.getParentId(), parentId))
                .toList();
        int count = directReplies.size(); // 直接子回复数量

        // 2. 递归统计每个直接子回复的子回复数量（累加）
        for (Comment directReply : directReplies) {
            count += countAllReplies(directReply.getId(), allReplies); // 累加子回复的子回复数量
        }

        return count;
    }

    private Boolean checkHasLiked(Long id, Long userId) {
        return stringRedisTemplate.opsForSet().isMember(COMMENT_LIKE_PREFIX + id, userId.toString());
    }
}
