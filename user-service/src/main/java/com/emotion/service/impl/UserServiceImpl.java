package com.emotion.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.lang.Validator;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.emotion.client.RecordServiceClient;
import com.emotion.client.SocialServiceClient;
import com.emotion.constants.LoginTypeConstant;
import com.emotion.constants.RedisConstant;
import com.emotion.context.UserContext;
import com.emotion.domain.dto.BindThirdDTO;
import com.emotion.domain.dto.LoginDTO;
import com.emotion.domain.dto.UpdateInfoDTO;
import com.emotion.domain.entity.MessageOutbox;
import com.emotion.domain.entity.UserLoginLog;
import com.emotion.domain.entity.UserThirdAccount;
import com.emotion.domain.event.FollowEvent;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.LoginByThirdVO;
import com.emotion.domain.vo.UserCountVO;
import com.emotion.domain.vo.UserInfoVO;
import com.emotion.domain.vo.UserProfileVO;
import com.emotion.exception.RestException;
import com.emotion.factory.ThirdLoginStrategyFactory;
import com.emotion.rest.RestResponse;
import com.emotion.service.MessageOutboxService;
import com.emotion.service.UserLoginLogService;
import com.emotion.service.UserService;
import com.emotion.service.UserThirdAccountService;
import com.emotion.strategy.ref.ThirdLoginUserInfo;
import com.emotion.utils.IdUtil;
import com.emotion.utils.JwtUtil;
import com.emotion.utils.RequestUtil;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.User;
import com.emotion.mapper.UserMapper;
import org.springframework.transaction.annotation.Transactional;


import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import static com.emotion.constants.RedisConstant.*;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private UserMapper baseMapper;

    @Resource
    private UserLoginLogService userLoginLogService;

    @Resource
    private UserThirdAccountService userThirdAccountService;

    @Resource
    private MessageOutboxService messageOutboxService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private ThirdLoginStrategyFactory thirdLoginStrategyFactory;

    @Resource
    private SocialServiceClient socialServiceClient;

    @Resource
    private RecordServiceClient recordServiceClient;

    @Resource
    private Executor asyncExecutor;


    @Override
    @Transactional
    public String loginByCode(LoginDTO.LoginByCodeDTO dto, HttpServletRequest request) {
        String code = dto.getCode();
        String key = RedisConstant.PHONE_SENT + dto.getPhone();
        String repeatKey = RedisConstant.REPEAT_SENT + dto.getPhone();
        String cacheCode = Objects.requireNonNull(redisTemplate.opsForValue().get(key)).toString();
        if (StrUtil.isEmpty(cacheCode)) {
            throw new RestException(400, "验证码已过期");
        }
        if (!code.equals(cacheCode)) {
            throw new RestException(400, "验证码不正确");
        }
        redisTemplate.delete(List.of(key, repeatKey));

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, dto.getPhone());
        User user = baseMapper.selectOne(queryWrapper);
        // 若用户不存在则直接新建用户
        if (Objects.isNull(user)) {
            user = new User();
            user.setId(IdUtil.snowflakeId());
            user.setPhone(dto.getPhone());
            user.setNickName(UUID.fastUUID().toString(true));
            user.setLastLoginTime(new Date());
            user.setFollowCount(0L);
            user.setFollowCount(0L);
            user.setTotalLikeCount(0L);
            baseMapper.insert(user);
        } else {
            // 每次登录都重置其最后登录时间
            user.setLastLoginTime(new Date());
            baseMapper.updateById(user);
        }

        // 缓存预热
        warmCache(user);

        UserLoginLog log = createUserLoginLog(request, user);
        log.setLoginType(LoginTypeConstant.PHONE_CODE);
        userLoginLogService.save(log);

        String token = JwtUtil.generateToken(user.getId());
        saveToken2Redis(token, user.getId());
        return token;
    }


    @Override
    public String loginByPassword(LoginDTO.LoginByPasswordDTO dto, HttpServletRequest request) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, dto.getPhone());
        User user = baseMapper.selectOne(queryWrapper);
        if (Objects.isNull(user)) {
            throw new RestException(400, "该手机号无法登录，请切换登录方式");
        }
        boolean checkPw = BCrypt.checkpw(dto.getPassword(), user.getPassword());
        if (!checkPw) {
            throw new RestException(400, "密码错误，请重新输入");
        }

        user.setLastLoginTime(new Date());
        baseMapper.updateById(user);

        UserLoginLog log = createUserLoginLog(request, user);
        log.setLoginType(LoginTypeConstant.PHONE_PASSWORD);
        userLoginLogService.save(log);

        String token = JwtUtil.generateToken(user.getId());
        saveToken2Redis(token, user.getId());

        return token;
    }

    @Override
    public LoginByThirdVO loginByThirdParty(LoginDTO.ThirdLoginDTO dto, HttpServletRequest request) {
        LoginByThirdVO vo = new LoginByThirdVO();

        String code = dto.getCode();
        String platform = dto.getPlatform();

        // 基于策略模式获取相关平台中的用户数据
        ThirdLoginUserInfo thirdLoginUserInfo = thirdLoginStrategyFactory.getStrategy(platform).handleLogin(code);

        LambdaQueryWrapper<UserThirdAccount> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserThirdAccount::getThirdUid, thirdLoginUserInfo.getOpenid());
        UserThirdAccount userThirdAccount = userThirdAccountService.getOne(queryWrapper);
        // 第一次登录未绑定，提示用户绑定手机号
        if (Objects.isNull(userThirdAccount)) {
            vo.setStatusCode("NEED_BIND_PHONE");
            vo.setNickname(thirdLoginUserInfo.getNickname());
            vo.setAvatar(thirdLoginUserInfo.getAvatar());
            vo.setOpenid(thirdLoginUserInfo.getOpenid());
            return vo;
        }

        Long userId = userThirdAccount.getUserId();
        User user = baseMapper.selectById(userId);
        user.setLastLoginTime(new Date());
        baseMapper.updateById(user);

        UserLoginLog log = createUserLoginLog(request, user);
        log.setLoginType(LoginTypeConstant.THIRD_PARTY);
        userLoginLogService.save(log);

        String token = JwtUtil.generateToken(userId);
        saveToken2Redis(token, userId);
        vo.setToken(token);
        return vo;
    }

    @Override
    @Transactional
    public String bindPhoneByThird(BindThirdDTO dto, HttpServletRequest request) {
        String phone = dto.getPhone();
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, phone);
        if (baseMapper.selectCount(queryWrapper) > 0) {
            throw new RestException(400, "当前手机号已绑定其他账号");
        }
        // 绑定过程中新建用户
        User user = new User();
        user.setId(IdUtil.snowflakeId());
        user.setPhone(phone);
        user.setNickName(dto.getNickname());
        user.setAvatarUrl(dto.getAvatar());
        user.setLastLoginTime(new Date());
        user.setFollowCount(0L);
        user.setTotalLikeCount(0L);
        user.setFollowerCount(0L);
        baseMapper.insert(user);

        UserThirdAccount userThirdAccount = new UserThirdAccount();
        userThirdAccount.setId(IdUtil.snowflakeId());
        userThirdAccount.setUserId(user.getId());
        userThirdAccount.setThirdType("WeChat");
        userThirdAccount.setThirdNick(dto.getNickname());
        userThirdAccount.setThirdAvatar(dto.getAvatar());
        userThirdAccount.setThirdUid(dto.getOpenid());
        userThirdAccount.setBindTime(new Date());
        userThirdAccountService.save(userThirdAccount);

        UserLoginLog log = createUserLoginLog(request, user);
        log.setLoginType(LoginTypeConstant.THIRD_PARTY);

        return JwtUtil.generateToken(user.getId());
    }

    @Override
    public UserInfoVO getUserInfo() {
        /*
             基于数据库查询
             UserInfoVO vo = new UserInfoVO();
             Long userId = UserContext.getUserId();
             User user = baseMapper.selectById(userId);
             BeanUtils.copyProperties(user, vo);
             vo.setHasPassword(!StrUtil.isEmpty(user.getPassword()));
             LambdaQueryWrapper<UserThirdAccount> queryWrapper = new LambdaQueryWrapper<>();
             queryWrapper.eq(UserThirdAccount::getUserId, userId);
             queryWrapper.eq(UserThirdAccount::getThirdType, "wechat");
             vo.setHasBindWeChat(BooleanUtil.isTrue(userThirdAccountService.count(queryWrapper) > 0));
             return vo;
         */
        Long userId = UserContext.getUserId();
        if (userId == null) throw new RestException("用户未登录，请登录");
        String userInfoKey = USER_INFO_PREFIX + userId;

        // 先查缓存
        // 若缓存中存在则直接返回
        Map<Object, Object> userInfoMap = redisTemplate.opsForHash().entries(userInfoKey);
        if (!userInfoMap.isEmpty()) {
            return mapToUserInfoVO(userInfoMap);
        }

        // 若缓存中不存在则先查数据库
        User user = baseMapper.selectById(userId);
        if (user == null) {
            // 防止缓存穿透也可以对空值缓存并添加过期时间
            // 也可以采用布隆过滤器，不过使用布隆过滤器需要起定时任务将数据库中的用户id导入过滤器中
            // 布隆过滤器存在误判可能，若当前用户不存在则一定不存在，若存在则有可能不存在，所以需要进一步多判断一次
            redisTemplate.opsForValue().set(userInfoKey + ":empty", "", 5, TimeUnit.MINUTES);
            throw new RestException("当前用户不存在");
        }

        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setNickName(user.getNickName());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setEmail(user.getEmail());
        vo.setGender(user.getGender() == null ? "" : user.getGender().toString());

        fillField(user, vo);

        // 回写缓存
        saveUserInfoToCache(userId, vo);

        return vo;
    }

    private void fillField(User user, UserInfoVO vo) {
        vo.setHasPassword(!StrUtil.isEmpty(user.getPassword()));
        Long userId = user.getId();
        // redis中获取当前用户的关注数
        String followKey = FOLLOW_USER_PREFIX + userId;
        String fansKey = FANS_USER_PREFIX + userId;
        Long followCount = Boolean.TRUE.equals(redisTemplate.hasKey(followKey))
                ? redisTemplate.opsForSet().size(followKey)
                : Long.valueOf(user.getFollowCount() != null ? user.getFollowCount() : 0L);
        if (followCount != null) {
            vo.setFollowCount(followCount);
        }
        // redis中获取当前用户的粉丝数
        Long followerCount = Boolean.TRUE.equals(redisTemplate.hasKey(fansKey))
                ? redisTemplate.opsForSet().size(fansKey)
                : Long.valueOf(user.getFollowerCount() != null ? user.getFollowerCount() : 0L);
        if (followerCount != null) {
            vo.setFollowerCount(followerCount);
        }

        // 第三方信息绑定（单独查询）
        LambdaQueryWrapper<UserThirdAccount> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserThirdAccount::getUserId, userId);
        queryWrapper.eq(UserThirdAccount::getThirdType, "wechat");
        vo.setHasBindWeChat(BooleanUtil.isTrue(userThirdAccountService.count(queryWrapper) > 0));
    }

    @Override
    @Transactional
    public void updateInfo(UpdateInfoDTO dto) {
        Long userId = UserContext.getUserId();

        // 从缓存里面获取预热的个人信息
        String userInfoKey = USER_INFO_PREFIX + userId;
        Map<Object, Object> userInfoMap = redisTemplate.opsForHash().entries(userInfoKey);
        if (userInfoMap.isEmpty()) {
            // 若缓存为空，则先查询数据库
            User user = baseMapper.selectById(userId);
            if (user == null) {
                // 防止缓存穿透
                redisTemplate.opsForValue().set(USER_INFO_PREFIX + ":empty", "", 5, TimeUnit.MINUTES);
                throw new RestException("当前用户不存在");
            }
            // 直接根据dto和user来重建缓存
            rebuildUserCache(dto, user);
        }

        // 缓存不为空，则直接修改缓存数据
        // 更新非空字段
        if (StrUtil.isNotBlank(dto.getNickName())) {
            redisTemplate.opsForHash().put(userInfoKey, "nickName", dto.getNickName());
        }
        if (StrUtil.isNotBlank(dto.getAvatarUrl())) {
            redisTemplate.opsForHash().put(userInfoKey, "avatarUrl", dto.getAvatarUrl());
        }
        if (dto.getGender() != null) {
            redisTemplate.opsForHash().put(userInfoKey, "gender", dto.getGender());
        }
        if (dto.getBirthday() != null) {
            redisTemplate.opsForHash().put(userInfoKey, "birthday", dto.getBirthday());
        }
        if (StrUtil.isNotBlank(dto.getEmail())) {
            if (!Validator.isEmail(dto.getEmail())) {
                throw new RestException(400, "邮箱格式不正确");
            }
            redisTemplate.opsForHash().put(userInfoKey, "email", dto.getEmail());
        }

        // 异步线程生成消息并保存
        asyncExecutor.execute(() -> {
            LocalDateTime now = LocalDateTime.now();
            MessageOutbox msg = new MessageOutbox();
            msg.setId(IdUtil.snowflakeId());
            msg.setMessageType("USER_INFO_UPDATED");
            msg.setBizId(userId);
            msg.setPayload(JSONUtil.toJsonStr(dto));
            msg.setStatus((byte) 0);
            msg.setUpdatedAt(now);
            msg.setCreatedAt(now);
            messageOutboxService.save(msg);
        });
    }


    @Override
    public Boolean checkUserExist(Long userId) {
        // 1。先查缓存
        String existKey = "user:exist:" + userId;
        String cached = (String) redisTemplate.opsForValue().get(existKey);
        if (cached == null) {
            // 2.查数据库
            User user = baseMapper.selectById(userId);
            boolean exists = !Objects.isNull(user) && user.getStatus() != 0;

            // 3、缓存结果
            redisTemplate.opsForValue().set(existKey, String.valueOf(exists), 5, TimeUnit.MINUTES);
            return exists;
        }
        return Boolean.valueOf(cached);
    }

    @Override
    @Transactional
    public void updateFollowCount(FollowEvent event) {
        Long currentUserId = event.getCurrentUserId();
        Long targetUserId = event.getTargetUserId();
        Integer operationType = event.getOperationType();
        int change = (operationType == 1) ? 1 : -1;

        // 更新当前用户的关注数(原子操作)
        baseMapper.updateFollowCount(currentUserId, change);
        baseMapper.updateFollowerCount(targetUserId, change);
    }

    @Override
    public UserProfileVO getUserInfoById(Long targetUserId) {
        // 验证该目标用户的存在性
        Boolean exist = checkUserExist(targetUserId);
        if (Boolean.FALSE.equals(exist)) {
            throw new RestException("当前用户不存在");
        }
        UserProfileVO vo = new UserProfileVO();
        User user = baseMapper.selectById(targetUserId);
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickName());
        vo.setAvatar(user.getAvatarUrl());
        // 远程调用social服务获取当前用户的粉丝数、关注数等信息
        RestResponse<UserCountVO> countResp = socialServiceClient.getUserCountById(targetUserId);
        if (!countResp.isSuccess() || countResp.getData() == null) {
            throw new RestException(404, "远程调用social服务失败");
        }
        UserCountVO data = countResp.getData();
        vo.setFollowCount(data.getFollowingCount());
        vo.setFollowerCount(data.getFollowerCount());
        vo.setHasFollowed(data.getHasFollowed());
        // 远程调用record服务获取目标用户的所有点赞数
        RestResponse<Long> totalLikeCountResp = recordServiceClient.queryRecordIds(targetUserId);
        if (!totalLikeCountResp.isSuccess() || totalLikeCountResp.getData() == null) {
            throw new RestException(404, "远程调用record服务失败");
        }
        vo.setTotalLikeCount(totalLikeCountResp.getData());

        return vo;
    }


    @Override
    public Map<Long, UserSimpleRef> getSimpleInfo(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) return Map.of();
        Map<Long, UserSimpleRef> result = new HashMap<>();
        List<Long> uncachedIds = new ArrayList<>();
        String simpleInfoPrefix = "user:simple:info:";

        // 批量查询缓存
        for (Long id : ids) {
            String simpleInfoKey = simpleInfoPrefix + id;
            String cached = (String) redisTemplate.opsForValue().get(simpleInfoKey);
            if (cached != null) {
                result.put(id, JSONUtil.toBean(cached, UserSimpleRef.class));
            } else {
                uncachedIds.add(id);
            }
        }

        // 查询未缓存的用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        if (!uncachedIds.isEmpty()) {
            queryWrapper.eq(User::getStatus, (byte) 1).in(User::getId, uncachedIds);
            List<User> users = baseMapper.selectList(queryWrapper);
            for (User user : users) {
                UserSimpleRef ref = convertToRef(user);
                result.put(user.getId(), ref);

                // 异步缓存，避免阻塞
                String userKey = simpleInfoPrefix + user.getId();
                asyncExecutor.execute(() ->
                        redisTemplate.opsForValue().set(userKey, JSONUtil.toJsonStr(ref), 30, TimeUnit.MINUTES)
                );
            }
        }
        return result;
    }

    private UserSimpleRef convertToRef(User user) {
        if (user == null) return null;
        UserSimpleRef ref = new UserSimpleRef();
        ref.setNickName(user.getNickName());
        ref.setUserId(user.getId());
        ref.setAvatarUrl(user.getAvatarUrl());
        return ref;
    }

    @Override
    public void logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            redisTemplate.delete("login:token:" + token);
        }
    }

    private UserLoginLog createUserLoginLog(HttpServletRequest request, User user) {
        UserLoginLog log = new UserLoginLog();
        log.setUserId(user.getId());
        log.setId(IdUtil.snowflakeId());
        log.setStatus((byte) 1);
        log.setLoginTime(new Date());
        log.setLoginIp(RequestUtil.getClientIp(request));
        log.setLoginDevice(RequestUtil.getUserAgentInfo(request));
        return log;
    }

    private void saveToken2Redis(String token, Long userId) {
        redisTemplate.opsForValue().set(RedisConstant.TOKEN_PREFIX + token, String.valueOf(userId), 30L, TimeUnit.MINUTES);
    }

    private void saveUserInfoToCache(Long userId, UserInfoVO vo) {
        String key = USER_INFO_PREFIX + userId;
        Map<String, Object> writeMap = new HashMap<>();

        if (vo.getId() != null) writeMap.put("id", String.valueOf(vo.getId()));
        if (vo.getNickName() != null) writeMap.put("nickName", vo.getNickName());
        if (vo.getEmail() != null) writeMap.put("email", vo.getEmail());
        if (vo.getAvatarUrl() != null) writeMap.put("avatarUrl", vo.getAvatarUrl());
        if (vo.getGender() != null) writeMap.put("gender", vo.getGender());
        if (vo.getBirthday() != null) {
            writeMap.put("birthday", vo.getBirthday().toString());
        }
        if (vo.getHasPassword() != null) writeMap.put("hasPassword", String.valueOf(vo.getHasPassword()));
        if (vo.getHasBindWeChat() != null) writeMap.put("hasBindWeChat", String.valueOf(vo.getHasBindWeChat()));
        if (vo.getFollowCount() != null) writeMap.put("followCount", vo.getFollowCount());
        if (vo.getFollowerCount() != null) writeMap.put("followerCount", vo.getFollowerCount());
        if (vo.getTotalLikeCount() != null) writeMap.put("totalLikeCount", vo.getTotalLikeCount());

        if (!writeMap.isEmpty()) {
            redisTemplate.opsForHash().putAll(key, writeMap);
            // 设个 TTL，防止长期没访问导致缓存堆积（可根据业务调整）
            redisTemplate.expire(key, 30, TimeUnit.MINUTES);
        }
    }


    private UserInfoVO mapToUserInfoVO(Map<Object, Object> map) {
        UserInfoVO vo = new UserInfoVO();

        vo.setId(Long.parseLong((String) map.get("id")));
        vo.setNickName((String) map.get("nickName"));
        vo.setEmail((String) map.get("email"));
        vo.setAvatarUrl((String) map.get("avatarUrl"));
        vo.setGender((String) map.get("gender"));
        vo.setBirthday(LocalDate.parse((String) map.get("birthday"), DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        vo.setHasPassword(BooleanUtil.isTrue((map.get("hasPassword")).equals("true")));
        vo.setHasBindWeChat(BooleanUtil.isTrue((map.get("hasBindWeChat")).equals("true")));
        vo.setFollowCount(map.get("followCount") == null ? 0L : Long.parseLong(map.get("followCount").toString()));
        vo.setFollowerCount(map.get("followerCount") == null ? 0L : Long.parseLong(map.get("followerCount").toString()));
        vo.setTotalLikeCount(map.get("totalLikeCount") == null ? 0L : Long.parseLong(map.get("totalLikeCount").toString()));

        return vo;
    }

    private void warmCache(User user) {
        Long userId = user.getId();
        String userInfoKey = USER_INFO_PREFIX + userId;
        String followKey = FOLLOW_USER_PREFIX + userId;
        String fansKey = FANS_USER_PREFIX + userId;
        String totalLikeCountKey = TOTAL_LIKE_COUNT_PREFIX + userId;
        Map<String, Object> writeMap = new HashMap<>();

        writeMap.put("id", String.valueOf(userId));
        writeMap.put("nickName", user.getNickName());
        writeMap.put("email", user.getEmail() == null ? "" : user.getEmail());
        writeMap.put("avatarUrl", user.getAvatarUrl() == null ? "" : user.getAvatarUrl());
        writeMap.put("gender", user.getGender() == null ? "" : user.getGender().toString());
        writeMap.put("birthday", user.getBirthday() == null ? "" : user.getBirthday().toString());
        writeMap.put("hasPassword", "false");
        writeMap.put("hasBindWeChat", "false");
        boolean followIsExists = Boolean.TRUE.equals(redisTemplate.hasKey(followKey));
        writeMap.put("followCount", !followIsExists ? user.getFollowCount() : redisTemplate.opsForSet().size(followKey));
        boolean fansIsExists = Boolean.TRUE.equals(redisTemplate.hasKey(fansKey));
        writeMap.put("followerCount", !fansIsExists ? user.getFollowerCount() : redisTemplate.opsForSet().size(fansKey));
        boolean totalLikeCountExists = Boolean.TRUE.equals(redisTemplate.hasKey(totalLikeCountKey));
        writeMap.put("totalLikeCount", !totalLikeCountExists ? user.getTotalLikeCount() : Long.valueOf(Objects.requireNonNull(redisTemplate.opsForValue().get(totalLikeCountKey)).toString()));

        redisTemplate.opsForHash().putAll(userInfoKey, writeMap);
        // 设个 TTL，防止长期没访问导致缓存堆积（可根据业务调整）keys
        redisTemplate.expire(userInfoKey, 30, TimeUnit.MINUTES);
    }

    private void rebuildUserCache(UpdateInfoDTO dto, User user) {
        Long userId = user.getId();
        String userInfoKey = USER_INFO_PREFIX + userId;
        String followKey = FOLLOW_USER_PREFIX + userId;
        String fansKey = FANS_USER_PREFIX + userId;
        String totalLikeCountKey = TOTAL_LIKE_COUNT_PREFIX + userId;
        Map<String, Object> writeMap = new HashMap<>();
        writeMap.put("id", String.valueOf(user.getId()));
        writeMap.put("nickName", StrUtil.isBlank(dto.getNickName()) ? "" : dto.getNickName());
        writeMap.put("email", StrUtil.isBlank(dto.getEmail()) ? "" : dto.getEmail());
        writeMap.put("avatarUrl", StrUtil.isBlank(dto.getAvatarUrl()) ? "" : dto.getAvatarUrl());
        writeMap.put("gender", dto.getGender() == null ? "" : user.getGender());
        writeMap.put("birthday", dto.getBirthday() == null ? "" : user.getBirthday().toString());
        writeMap.put("hasPassword", "false");
        writeMap.put("hasBindWeChat", "false");
        boolean followIsExists = Boolean.TRUE.equals(redisTemplate.hasKey(followKey));
        writeMap.put("followCount", !followIsExists ? user.getFollowCount() : redisTemplate.opsForSet().size(followKey));
        boolean fansIsExists = Boolean.TRUE.equals(redisTemplate.hasKey(fansKey));
        writeMap.put("followerCount", !fansIsExists ? user.getFollowerCount() : redisTemplate.opsForSet().size(fansKey));
        boolean totalLikeCountExists = Boolean.TRUE.equals(redisTemplate.hasKey(totalLikeCountKey));
        writeMap.put("totalLikeCount", !totalLikeCountExists ? user.getTotalLikeCount() : Long.valueOf(Objects.requireNonNull(redisTemplate.opsForValue().get(totalLikeCountKey)).toString()));

        redisTemplate.opsForHash().putAll(userInfoKey, writeMap);
        // 设个 TTL，防止长期没访问导致缓存堆积（可根据业务调整）
        redisTemplate.expire(userInfoKey, 30, TimeUnit.MINUTES);
    }
}
