package com.yupi.springbootinit.controller;

import com.yupi.springbootinit.common.BaseResponse;
import com.yupi.springbootinit.common.ResultUtils;
import com.yupi.springbootinit.rag.model.RecipePassage;
import com.yupi.springbootinit.rag.service.RecipeRagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RAG 搜索测试接口
 */
@RestController
@RequestMapping("/rag")
@Tag(name = "RAG搜索接口")
@Slf4j
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RagSearchController {

    @Resource
    private RecipeRagService recipeRagService;

    /**
     * 语义搜索菜谱
     * @param query 搜索关键词，如 "红烧肉怎么做" "快手早餐" "高蛋白食谱"
     * @param topK 返回结果数量，默认5
     */
    @GetMapping("/search")
    @Operation(summary = "语义搜索菜谱")
    public BaseResponse<List<RecipePassage>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK) {
        log.info("RAG 搜索: query={}, topK={}", query, topK);
        List<RecipePassage> results = recipeRagService.search(query, topK);
        return ResultUtils.success(results);
    }

    /**
     * 按分类搜索菜谱
     * @param query 搜索关键词
     * @param category 分类，如 "家常菜" "西餐" "快手菜"
     * @param topK 返回结果数量
     */
    @GetMapping("/search/category")
    @Operation(summary = "按分类语义搜索菜谱")
    public BaseResponse<List<RecipePassage>> searchByCategory(
            @RequestParam String query,
            @RequestParam String category,
            @RequestParam(defaultValue = "5") int topK) {
        log.info("RAG 分类搜索: query={}, category={}, topK={}", query, category, topK);
        List<RecipePassage> results = recipeRagService.searchByCategory(query, category, topK);
        return ResultUtils.success(results);
    }

    /**
     * 按用户搜索菜谱
     * @param query 搜索关键词
     * @param userId 用户ID
     * @param topK 返回结果数量
     */
    @GetMapping("/search/user")
    @Operation(summary = "按用户语义搜索菜谱")
    public BaseResponse<List<RecipePassage>> searchByUser(
            @RequestParam String query,
            @RequestParam Long userId,
            @RequestParam(defaultValue = "5") int topK) {
        log.info("RAG 用户搜索: query={}, userId={}, topK={}", query, userId, topK);
        List<RecipePassage> results = recipeRagService.searchByUser(query, userId, topK);
        return ResultUtils.success(results);
    }

    /**
     * 获取向量库统计信息
     */
    @GetMapping("/stats")
    @Operation(summary = "获取向量库统计")
    public BaseResponse<String> getStats() {
        long count = recipeRagService.count();
        return ResultUtils.success("向量库记录数: " + count);
    }
}
