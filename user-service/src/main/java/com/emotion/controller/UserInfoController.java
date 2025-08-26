package com.emotion.controller;

import com.emotion.domain.dto.UpdateInfoDTO;
import com.emotion.domain.ref.UserSimpleRef;
import com.emotion.domain.vo.UserInfoVO;
import com.emotion.domain.vo.UserProfileVO;
import com.emotion.rest.RestResponse;
import com.emotion.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "用户信息")
@RequestMapping("/user/info")
@RequiredArgsConstructor
public class UserInfoController {

    private final UserService userService;

    @Operation(summary = "个人信息")
    @GetMapping("/me")
    public RestResponse<UserInfoVO> getUserInfo() {
        return RestResponse.success(userService.getUserInfo());
    }


    @PostMapping("/update-info")
    @Operation(summary = "修改用户个人信息")
    public RestResponse<Object> updateInfo(@RequestBody UpdateInfoDTO dto) {
        userService.updateInfo(dto);
        return RestResponse.success();
    }

    // 服务调用
    @PostMapping("/exists")
    public RestResponse<Boolean> checkUserExist(@RequestParam(value = "userId") Long userId) {
        return RestResponse.success(userService.checkUserExist(userId));
    }


    @Operation(summary = "查询目标用户信息")
    @GetMapping("/{targetUserId}")
    public RestResponse<UserProfileVO> getUserInfoById(@PathVariable("targetUserId") Long targetUserId) {
        return RestResponse.success(userService.getUserInfoById(targetUserId));
    }

    // 仅远程调用
    @GetMapping("/getUserSimpleInfo")
    public RestResponse<Map<Long, UserSimpleRef>> getSimpleInfo(@RequestParam("ids")List<Long>ids) {
        return RestResponse.success(userService.getSimpleInfo(ids));
    }
}
