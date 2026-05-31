package com.yupi.springbootinit.rag.model;

/**
 * 分片类型枚举
 */
public enum ChunkType {
    
    /**
     * 菜谱标题
     */
    TITLE("title"),
    
    /**
     * 菜谱介绍
     */
    INTRO("intro"),
    
    /**
     * 食材清单
     */
    INGREDIENTS("ingredients"),
    
    /**
     * 单个步骤
     */
    STEP("step"),
    
    /**
     * 完整菜谱内容（用于广泛搜索）
     */
    FULL("full");
    
    private final String value;
    
    ChunkType(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
    
    public static ChunkType fromValue(String value) {
        for (ChunkType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown chunk type: " + value);
    }
}
