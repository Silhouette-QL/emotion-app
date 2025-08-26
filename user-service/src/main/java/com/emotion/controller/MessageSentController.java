package com.emotion.controller;

import com.emotion.domain.dto.SentDTO;
import com.emotion.rest.RestResponse;
import com.emotion.service.MessageSentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "验证码消息发送")
@RestController
@RequestMapping("/user/code")
public class MessageSentController {

    @Resource
    private MessageSentService messageSentService;


    @PostMapping("/byPhone")
    public RestResponse<String> sentCodeByPhone(@Validated @RequestBody SentDTO.PhoneDTO dto) {
        messageSentService.sentCodeByPhone(dto.getPhone());
        return RestResponse.success("验证码已发送");
    }
}
