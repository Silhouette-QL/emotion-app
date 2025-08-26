package com.emotion.client;

import com.emotion.domain.dto.FollowCountDTO;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.rest.RestResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(value = "user-service", path = "/user/info")
public interface UserServiceFeignClient {

    // 查询用户是否存在
    @PostMapping("/exists")
    RestResponse<Boolean> checkUserExist(@RequestParam(value = "userId") Long userId);

    // 更新关注数以及粉丝数，关注或取关操作
    @PostMapping("/updateFollowCount")
    RestResponse<Object> updateFollowCount(@RequestBody FollowCountDTO dto);

    // 批量获取目标用户的头像昵称等信息
    @GetMapping("/getUserSimpleInfo")
    RestResponse<Map<Long, UserSimpleRef>> getSimpleInfo(@RequestParam("ids") List<Long> ids);

}
