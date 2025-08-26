package com.emotion.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.emotion.domain.entity.EmotionFile;
import com.emotion.mapper.EmotionFileMapper;
import com.emotion.service.EmotionFileService;
@Service
public class EmotionFileServiceImpl extends ServiceImpl<EmotionFileMapper, EmotionFile> implements EmotionFileService{

}
