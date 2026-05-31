package com.yupi.springbootinit.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.springbootinit.mapper.RecipeTagMapper;
import com.yupi.springbootinit.model.entity.RecipeTag;
import com.yupi.springbootinit.service.RecipeTagService;
import org.springframework.stereotype.Service;

/**
* @author cxw
* @description 针对表【recipe_tag(菜谱标签)】的数据库操作Service实现
* @createDate 2025-08-08 19:02:33
*/
@Service
public class RecipeTagServiceImpl extends ServiceImpl<RecipeTagMapper, RecipeTag>
    implements RecipeTagService {

}




