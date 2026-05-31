package com.yupi.springbootinit.rag.service;

import com.yupi.springbootinit.rag.model.RecipePassage;
import com.yupi.springbootinit.rag.model.RecipeVector;

import java.util.List;

/**
 * 菜谱 RAG 服务接口
 * 提供向量存储的 CRUD 和相似度搜索功能
 */
public interface RecipeRagService {

    /**
     * 搜索相关菜谱段落
     *
     * @param query 查询文本
     * @param topK  返回结果数量
     * @return 相关段落列表（按相似度降序排列）
     */
    List<RecipePassage> search(String query, int topK);

    /**
     * 搜索相关菜谱段落（使用默认 topK）
     *
     * @param query 查询文本
     * @return 相关段落列表
     */
    List<RecipePassage> search(String query);

    /**
     * 按分类搜索
     *
     * @param query    查询文本
     * @param category 菜谱分类
     * @param topK     返回结果数量
     * @return 相关段落列表
     */
    List<RecipePassage> searchByCategory(String query, String category, int topK);

    /**
     * 按用户搜索
     *
     * @param query  查询文本
     * @param userId 用户 ID
     * @param topK   返回结果数量
     * @return 相关段落列表
     */
    List<RecipePassage> searchByUser(String query, Long userId, int topK);

    /**
     * 插入或更新向量记录
     *
     * @param recipeVector 向量实体
     */
    void upsert(RecipeVector recipeVector);

    /**
     * 批量插入或更新
     *
     * @param recipeVectors 向量实体列表
     */
    void bulkUpsert(List<RecipeVector> recipeVectors);

    /**
     * 按菜谱 ID 删除所有向量
     *
     * @param recipeId MySQL 菜谱 ID
     * @return 删除的记录数
     */
    int deleteByRecipeId(Long recipeId);

    /**
     * 按用户 ID 删除所有向量
     *
     * @param userId 用户 ID
     * @return 删除的记录数
     */
    int deleteByUserId(Long userId);

    /**
     * 检查菜谱是否已索引
     *
     * @param recipeId 菜谱 ID
     * @return 是否存在
     */
    boolean existsByRecipeId(Long recipeId);

    /**
     * 获取菜谱的向量记录数
     *
     * @param recipeId 菜谱 ID
     * @return 向量记录数
     */
    int countByRecipeId(Long recipeId);

    /**
     * 获取总向量记录数
     *
     * @return 总记录数
     */
    long count();
}
