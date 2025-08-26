package com.emotion.client;

import com.emotion.domain.vo.UserCountVO;
import com.emotion.rest.RestResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(value = "social-service", path = "/api/social")
public interface SocialServiceClient {
    @GetMapping("/follow/count")
    RestResponse<UserCountVO> getUserCountById(@RequestParam(value = "targetUserId") Long targetUserId);
}
