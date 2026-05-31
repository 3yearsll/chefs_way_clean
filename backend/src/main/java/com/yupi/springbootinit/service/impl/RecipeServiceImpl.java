package com.yupi.springbootinit.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.qcloud.cos.model.PutObjectResult;
import com.yupi.springbootinit.common.ErrorCode;
import com.yupi.springbootinit.config.CosClientConfig;
import com.yupi.springbootinit.constant.UserConstant;
import com.yupi.springbootinit.exception.BusinessException;
import com.yupi.springbootinit.exception.ThrowUtils;
import com.yupi.springbootinit.manager.CosManager;
import com.yupi.springbootinit.mapper.RecipeMapper;
import com.yupi.springbootinit.mapper.RecipeStepMapper;
import com.yupi.springbootinit.mapper.RecipeTagMapper;
import com.yupi.springbootinit.model.dto.recipe.RecipeAddRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeCoverRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeQueryRequest;
import com.yupi.springbootinit.model.dto.recipe.RecipeUpdateRequest;
import com.yupi.springbootinit.model.entity.Recipe;
import com.yupi.springbootinit.model.entity.User;
import com.yupi.springbootinit.model.vo.RecipeIngredientDetailVO;
import com.yupi.springbootinit.model.vo.RecipeVO;
import com.yupi.springbootinit.rag.event.RecipeChangeEvent;
import com.yupi.springbootinit.service.RecipeIngredientsService;
import com.yupi.springbootinit.service.RecipeService;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import jakarta.servlet.http.HttpServletRequest;

import com.yupi.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author cxw
* @description 针对表【recipe(菜谱)】的数据库操作Service实现
* @createDate 2025-08-08 19:02:33
*/
@Slf4j
@Service
public class RecipeServiceImpl extends ServiceImpl<RecipeMapper, Recipe> implements RecipeService {

    @Resource
    private RecipeStepMapper recipeStepMapper;

    @Resource
    private RecipeTagMapper recipeTagMapper;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private UserService userService;

    @Resource
    private CosManager cosManager;

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    @Lazy
    private RecipeIngredientsService recipeIngredientsService;

    @Resource
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    /**
     * 重写getById方法，实现多级缓存
     */
    @Override
    @Cacheable(value = "recipeInfo", key = "#id", unless = "#result == null")
    public Recipe getById(Serializable id) {
        if (id == null) {
            return null;
        }
        
        log.debug("从数据库查询菜谱，recipeId: {}", id);
        return super.getById(id);
    }

    /**
     * 添加分页查询菜谱列表的缓存方法
     */
    @Cacheable(value = "recipeList", 
               key = "#queryRequest.toString() + '_' + #queryRequest.current + '_' + #queryRequest.pageSize",
               unless = "#result == null || #result.records.isEmpty()")
    public Page<RecipeVO> listRecipeVOByPage(RecipeQueryRequest queryRequest) {
        if (queryRequest == null) {
            queryRequest = new RecipeQueryRequest();
        }
        
        log.debug("从数据库查询菜谱列表，查询条件: {}", queryRequest);
        
        // 构建查询条件
        QueryWrapper<Recipe> queryWrapper = this.getRecipeQueryWrapper(queryRequest);
        
        // 分页查询
        Page<Recipe> recipePage = new Page<>(queryRequest.getCurrent(), queryRequest.getPageSize());
        recipePage = this.page(recipePage, queryWrapper);
        
        // 转换为VO
        return this.getRecipeVOPage(recipePage);
    }

    /**
     * 获取用户菜谱列表（带缓存优化）
     */
    @Cacheable(value = "userRecipeList", 
               key = "#userId + '_' + #current + '_' + #pageSize",
               unless = "#result == null || #result.records.isEmpty()")
    public Page<RecipeVO> getUserRecipeVOByPage(Long userId, long current, long pageSize) {
        if (userId == null) {
            return new Page<>();
        }
        
        log.debug("从数据库查询用户菜谱列表，userId: {}", userId);
        
        QueryWrapper<Recipe> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        queryWrapper.orderByDesc("createTime");
        
        Page<Recipe> recipePage = new Page<>(current, pageSize);
        recipePage = this.page(recipePage, queryWrapper);
        
        return this.getRecipeVOPage(recipePage);
    }

    /**
     * create a recipe
     * @param recipeAddRequest
     * @param loginUser
     * @return
     */
    @Override
    @Caching(evict = {
        @CacheEvict(value = "recipeList", allEntries = true),
        @CacheEvict(value = "userRecipeList", key = "#loginUser.id + '_*'", allEntries = true)
    })
    public RecipeVO createRecipe(RecipeAddRequest recipeAddRequest, User loginUser ) {
        //copy properties
        Recipe recipe = new Recipe();
        BeanUtil.copyProperties(recipeAddRequest,recipe);

        //validate the data
        this.validRecipe(recipe);

        //convert tags to json array
        if(CollectionUtil.isNotEmpty(recipeAddRequest.getTags())){
            recipe.setTags(JSONUtil.toJsonStr(recipeAddRequest.getTags()));
        }

        //set userId
        recipe.setUserId(loginUser.getId());

        //save to database
        boolean result = this.save(recipe);
        ThrowUtils.throwIf(!result,ErrorCode.OPERATION_ERROR,"创建菜谱失败");
        
        log.info("创建菜谱成功，清除相关缓存，userId: {}", loginUser.getId());
        
        // 发布菜谱创建事件，触发 RAG 同步
        eventPublisher.publishEvent(RecipeChangeEvent.created(this, recipe));
        
        return RecipeVO.objToVo(recipe);
    }

    /**
     * edit the recipe
     * @param recipeUpdateRequest
     * @param loginUser
     */
    @Override
    @Caching(evict = {
        @CacheEvict(value = "recipeInfo", key = "#recipeUpdateRequest.id"),
        @CacheEvict(value = "recipeList", allEntries = true),
        @CacheEvict(value = "userRecipeList", allEntries = true)
    })
    public void editRecipe(RecipeUpdateRequest recipeUpdateRequest, User loginUser){
        //copy properties
        Recipe recipe = new Recipe();
        BeanUtil.copyProperties(recipeUpdateRequest,recipe);

        //validate the data
        this.validRecipe(recipe);

        //convert tags to json array
        recipe.setTags(JSONUtil.toJsonStr(recipeUpdateRequest.getTags()));

        //set edit time
        recipe.setUpdateTime(new Date());

        //check if old recipe exists
        Long id = recipe.getId();
        Recipe oldRecipe = this.getById(id);
        ThrowUtils.throwIf(ObjUtil.isNull(oldRecipe), ErrorCode.NOT_FOUND_ERROR);

        //check recipe auth
        this.checkRecipeAuth(oldRecipe,loginUser);

        //if tag has changed, convert it to json array
        if(ObjUtil.isNotEmpty(recipe.getTags())){
            recipe.setTags(JSONUtil.toJsonStr(recipeUpdateRequest.getTags()));
        }
        //update
        boolean result = this.updateById(recipe);
        ThrowUtils.throwIf(!result,ErrorCode.OPERATION_ERROR,"编辑食谱失败");

        log.info("编辑菜谱成功，清除相关缓存，recipeId: {}", id);
        
        // 发布菜谱更新事件，触发 RAG 同步
        // 重新获取完整的菜谱信息（包含所有字段）
        Recipe updatedRecipe = this.getById(id);
        eventPublisher.publishEvent(RecipeChangeEvent.updated(this, updatedRecipe));
    }

    @Override
    public QueryWrapper<Recipe> getRecipeQueryWrapper(RecipeQueryRequest recipeQueryRequest) {
        //validate the data
        ThrowUtils.throwIf(ObjUtil.isNull(recipeQueryRequest),ErrorCode.OPERATION_ERROR,"请求参数为空");
        QueryWrapper<Recipe> queryWrapper = new QueryWrapper<>();
        //fill the query wrapper
        Long id = recipeQueryRequest.getId();
        String name = recipeQueryRequest.getName();
        String category = recipeQueryRequest.getCategory();
        List<String> tags = recipeQueryRequest.getTags();
        String introduction = recipeQueryRequest.getIntroduction();
        String searchText = recipeQueryRequest.getSearchText();
        Long userId = recipeQueryRequest.getUserId();
        String sortField = recipeQueryRequest.getSortField();
        String sortOrder = recipeQueryRequest.getSortOrder();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);

        if(StrUtil.isNotBlank(searchText)){
            queryWrapper.and(
                    qw->qw.like("name",searchText)
                            .or()
                            .like("introduction",searchText)
            );
        }

        if(CollectionUtil.isNotEmpty(tags)){
            for(String tag:tags){
                queryWrapper.like("tags","\""+tag+"\"");
            }
        }
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    @Override
    @Caching(evict = {
        @CacheEvict(value = "recipeInfo", key = "#id"),
        @CacheEvict(value = "recipeList", allEntries = true),
        @CacheEvict(value = "userRecipeList", allEntries = true)
    })
    public void deleteRecipe(Long id, User loginUser) {
        //
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);

        //query old recipe
        Recipe recipeToBeDeleted = this.getById(id);

        ThrowUtils.throwIf(ObjUtil.isNull(recipeToBeDeleted), ErrorCode.NOT_FOUND_ERROR,"要删除的菜谱不存在");

        //delete recipe
        boolean result = this.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR,"从数据库中删除菜谱失败");
        
        log.info("删除菜谱成功，清除相关缓存，recipeId: {}", id);
        
        // 发布菜谱删除事件，触发 RAG 同步删除
        eventPublisher.publishEvent(RecipeChangeEvent.deleted(this, id));
    }


    /**
     * validate the data
     * @param recipe
     */
    @Override
    public void validRecipe(Recipe recipe){
        ThrowUtils.throwIf(recipe.getName().length()>50, ErrorCode.PARAMS_ERROR,"菜谱名称超过50字");
        ThrowUtils.throwIf(recipe.getCategory().length()>64, ErrorCode.PARAMS_ERROR,"菜谱名称超过64字");
        ThrowUtils.throwIf(recipe.getIntroduction().length()>512, ErrorCode.PARAMS_ERROR,"菜谱简介超过512字");
    }

    /**
     * check user auth (loginUser.userId must equal to recipe.userId)
     * @param recipe
     * @param loginUser
     */
    @Override
    public void checkRecipeAuth(Recipe recipe,User loginUser ){
        ThrowUtils.throwIf(!recipe.getUserId().equals(loginUser.getId())&& !loginUser.getUserRole().equals(UserConstant.ADMIN_ROLE),ErrorCode.NO_AUTH_ERROR);
    }

    @Override
    public RecipeVO getRecipeVO(Recipe recipe) {
        return RecipeVO.objToVo(recipe);
    }

    @Override
    public Page<RecipeVO> getRecipeVOPage(Page<Recipe> recipePage) {
        List<Recipe> recipeList = recipePage.getRecords();
        Page<RecipeVO> recipeVOPage = new Page<>(recipePage.getCurrent(), recipePage.getSize(), recipePage.getTotal());
        if (CollUtil.isEmpty(recipeList)) {
            return recipeVOPage;
        }
        // obj list to vo list
        List<RecipeVO> recipeVOList = recipeList.stream().map(RecipeVO::objToVo).collect(Collectors.toList());
        recipeVOPage.setRecords(recipeVOList);
        return recipeVOPage;
    }

    @Override
    @Caching(evict = {
        @CacheEvict(value = "recipeInfo", key = "#recipeCoverRequest.recipeId", condition = "#recipeCoverRequest.recipeId != null"),
        @CacheEvict(value = "recipeList", allEntries = true),
        @CacheEvict(value = "userRecipeList", allEntries = true)
    })
    public String updateRecipeCover(@RequestPart("file") MultipartFile multipartFile, RecipeCoverRequest recipeCoverRequest, User loginUser) throws IOException {
        Long recipeId = recipeCoverRequest.getRecipeId();
        Boolean isCreating = recipeCoverRequest.getIsCreating();

        Recipe recipe = null;
        String previousCoverKey = null;
        
        // 根据是否为创建场景进行不同的权限验证
        if (isCreating != null && isCreating) {
            // 创建场景：只验证用户是否登录
            ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "用户未登录");
            
            // 创建场景下，recipeId 可能为空或0，不需要查询菜谱记录
            if (recipeId != null && recipeId > 0) {
                recipe = this.getById(recipeId);
                if (recipe != null) {
                    previousCoverKey = recipe.getCoverKey();
                }
            }
            
            // 创建场景下，还需要检查是否有之前上传的临时文件需要删除
            // 通过Session或其他方式获取之前的临时文件URL（这里简化处理）
            // 实际项目中可以考虑在Redis中存储用户的临时文件信息
            
        } else {
            // 更新场景：进行完整的权限验证
            ThrowUtils.throwIf(recipeId == null || recipeId <= 0, ErrorCode.PARAMS_ERROR, "菜谱ID不能为空");
            recipe = this.getById(recipeId);
            ThrowUtils.throwIf(recipe == null, ErrorCode.NOT_FOUND_ERROR, "菜谱不存在");
            checkRecipeAuth(recipe, loginUser);
            previousCoverKey = recipe.getCoverKey();
        }

        // 验证文件类型和大小
        ThrowUtils.throwIf(multipartFile.isEmpty(), ErrorCode.PARAMS_ERROR, "上传文件不能为空");
        ThrowUtils.throwIf(multipartFile.getSize() > 5 * 1024 * 1024, ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
        
        // 验证文件类型
        String originalFilename = multipartFile.getOriginalFilename();
        String fileExtension = getFileExtension(originalFilename);
        if (!isValidImageExtension(fileExtension)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "只支持 JPG、JPEG、PNG、GIF 格式的图片");
        }

        // 删除之前的封面图片（如果存在）
        if (StringUtils.isNotBlank(previousCoverKey)) {
            deletePreviousCoverImage(previousCoverKey);
        }
        
        String uploadPathPrefix = String.format("recipeCover/%s/", loginUser.getId());
        
        // 生成文件标识符
        String fileIdentifier = (recipeId != null && recipeId > 0) 
            ? String.valueOf(recipeId)
            : loginUser.getId().toString();
            
        String uploadFileName = String.format("%s_%s%s", fileIdentifier, System.currentTimeMillis(), fileExtension);
        String uploadFilePath = uploadPathPrefix + uploadFileName;
        
        // 创建临时文件并确保清理
        File tempFile = null;
        try {
            tempFile = File.createTempFile("recipe_cover_", fileExtension);
            multipartFile.transferTo(tempFile);
            
            PutObjectResult putObjectResult = cosManager.putObject(uploadFilePath, tempFile);

            String tempUrl;
            // 检查CIUploadResult是否存在，如果不存在则使用上传的文件路径
            if (putObjectResult.getCiUploadResult() != null && putObjectResult.getCiUploadResult().getOriginalInfo() != null) {
                tempUrl = putObjectResult.getCiUploadResult().getOriginalInfo().getKey();
            } else {
                tempUrl = uploadFilePath;
            }

            // 返回完整的COS URL
            String cosHost = cosClientConfig.getHost();
            log.info("COS Host: {}", cosHost);
            String url = String.format("%s/%s", cosHost, tempUrl);
            log.info("Generated URL: {}", url);

            // 只有在更新场景下才更新数据库中的菜谱记录
            if (recipe != null) {
                recipe.setCoverKey(url);
                boolean updateResult = this.updateById(recipe);
                ThrowUtils.throwIf(!updateResult, ErrorCode.OPERATION_ERROR, "更新菜谱封面失败");
                
                log.info("更新菜谱封面成功，recipeId: {}", recipe.getId());
            }
            
            return url;
        } catch (Exception e) {
            log.error("上传封面图片失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "上传封面图片失败: " + e.getMessage());
        } finally {
            // 清理临时文件
            if (tempFile != null && tempFile.exists()) {
                boolean deleted = tempFile.delete();
                if (!deleted) {
                    log.warn("临时文件删除失败: {}", tempFile.getAbsolutePath());
                }
            }
        }
    }

    /**
     * 删除之前的封面图片
     * @param coverKey 封面图片的完整URL或Key
     */
    private void deletePreviousCoverImage(String coverKey) {
        try {
            if (StringUtils.isBlank(coverKey)) {
                return;
            }
            
            String objectKey;
            String target = "recipeCover";
            
            // 如果是完整URL，提取对象键
            if (coverKey.startsWith("http")) {
                int startIndex = coverKey.indexOf(target);
                if (startIndex != -1) {
                    objectKey = coverKey.substring(startIndex);
                } else {
                    log.warn("无法从URL中提取对象键: {}", coverKey);
                    return;
                }
            } else {
                // 如果已经是对象键
                objectKey = coverKey;
            }
            
            cosManager.deleteObject(objectKey);
            log.info("成功删除之前的封面图片: {}", objectKey);
            
        } catch (Exception e) {
            log.error("删除之前的封面图片失败: {}", coverKey, e);
            // 删除失败不影响新图片的上传，只记录日志
        }
    }

    /**
     * 验证图片文件扩展名
     * @param extension 文件扩展名
     * @return 是否为有效的图片格式
     */
    private boolean isValidImageExtension(String extension) {
        if (StringUtils.isBlank(extension)) {
            return false;
        }
        String lowerExtension = extension.toLowerCase();
        return lowerExtension.equals(".jpg") || 
               lowerExtension.equals(".jpeg") || 
               lowerExtension.equals(".png") || 
               lowerExtension.equals(".gif");
    }

    /**
     * 获取文件扩展名
     * @param filename 文件名
     * @return 文件扩展名（包含点）
     */
    private String getFileExtension(String filename) {
        if (StrUtil.isBlank(filename)) {
            return ".jpg";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return ".jpg";
        }
        return filename.substring(lastDotIndex);
    }

    @Override
    public RecipeVO getRecipeVOWithIngredients(Long recipeId) {
        ThrowUtils.throwIf(recipeId == null, ErrorCode.PARAMS_ERROR);
        
        // 1. 获取菜谱基础信息
        Recipe recipe = this.getById(recipeId);
        if (recipe == null) {
            return null;
        }
        
        // 2. 转换为 RecipeVO
        RecipeVO recipeVO = this.getRecipeVO(recipe);
        
        // 3. 使用现有方法获取食材详情
        List<RecipeIngredientDetailVO> ingredients = 
            recipeIngredientsService.getRecipeIngredientDetails(recipeId);
        
        // 4. 设置食材信息
        recipeVO.setIngredients(ingredients);
        
        // 5. 按分类分组
        Map<String, List<RecipeIngredientDetailVO>> ingredientsByCategory = 
            ingredients.stream().collect(Collectors.groupingBy(
                RecipeIngredientDetailVO::getCategory));
        recipeVO.setIngredientsByCategory(ingredientsByCategory);
        
        // 6. 计算统计信息
        recipeVO.setIngredientSummary(calculateIngredientSummary(ingredients));
        
        return recipeVO;
    }

    /**
     * 计算食材统计信息
     * @param ingredients 食材详情列表
     * @return 统计信息
     */
    private RecipeVO.IngredientSummary calculateIngredientSummary(List<RecipeIngredientDetailVO> ingredients) {
        RecipeVO.IngredientSummary summary = new RecipeVO.IngredientSummary();
        
        summary.setTotalCount(ingredients.size());
        summary.setMainCount((int) ingredients.stream()
            .filter(i -> "main".equals(i.getCategory())).count());
        summary.setAuxiliaryCount((int) ingredients.stream()
            .filter(i -> "auxiliary".equals(i.getCategory())).count());
        summary.setSeasoningCount((int) ingredients.stream()
            .filter(i -> "seasoning".equals(i.getCategory())).count());
        
        return summary;
    }

    @Override
    public List<RecipeVO> getAllRecipesSimple() {
        // 查询所有菜谱的基本字段（不包含步骤、图片等）
        List<Recipe> recipes = this.list();
        
        // 转换为简化的 RecipeVO（只设置必要字段）
        return recipes.stream().map(recipe -> {
            RecipeVO vo = new RecipeVO();
            vo.setId(recipe.getId());
            vo.setName(recipe.getName());
            // tags 在数据库中是 JSON 字符串，需要转换为 List
            vo.setTags(JSONUtil.toList(recipe.getTags(), String.class));
            // 使用真实的总耗时
            vo.setTotalTime(recipe.getTotalTime());
            return vo;
        }).collect(Collectors.toList());
    }
}
