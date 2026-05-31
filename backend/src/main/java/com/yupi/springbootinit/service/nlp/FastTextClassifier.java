package com.yupi.springbootinit.service.nlp;

import ai.djl.MalformedModelException;
import ai.djl.fasttext.FtModel;
import ai.djl.fasttext.zoo.nlp.textclassification.FtTextClassification;
import ai.djl.modality.Classifications;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * FastText 分类器 - 使用 DJL 加载模型
 * 纯 Java 实现，无需 Python 服务
 *
 * @author cxw
 */
@Slf4j
@Component
public class FastTextClassifier {

    @Value("${fasttext.model.path:/Users/cxw/Codes/chefs_way2/ml-training/cooking_step_classifier.bin}")
    private String modelPath;

    private FtModel model;
    private FtTextClassification block;
    private boolean available = false;

    @PostConstruct
    public void init() {
        try {
            loadModel();
        } catch (Exception e) {
            log.warn("FastText 模型加载失败，将使用纯规则分类: {}", e.getMessage());
            available = false;
        }
    }

    private void loadModel() throws IOException, MalformedModelException {
        Path path = Paths.get(modelPath);
        
        if (!Files.exists(path)) {
            log.warn("模型文件不存在: {}", modelPath);
            return;
        }

        log.info("加载 FastText 模型: {}", path.toAbsolutePath());

        model = new FtModel("cooking_step_classifier");
        model.load(path);
        
        block = (FtTextClassification) model.getBlock();
        available = true;

        log.info("FastText 模型加载成功！");
    }

    @PreDestroy
    public void cleanup() {
        if (model != null) {
            model.close();
        }
    }

    /**
     * 预测文本分类
     *
     * @param text 输入文本
     * @return 预测结果
     */
    public PredictResult predict(String text) {
        if (!available || block == null) {
            return new PredictResult("prep", 0.0);
        }

        try {
            Classifications result = block.classify(text, 1);
            if (result.items().isEmpty()) {
                return new PredictResult("prep", 0.0);
            }

            Classifications.Classification best = result.best();
            String label = best.getClassName().replace("__label__", "");
            double confidence = best.getProbability();

            return new PredictResult(label, confidence);

        } catch (Exception e) {
            log.error("FastText 预测失败: {}", e.getMessage());
            return new PredictResult("prep", 0.0);
        }
    }

    /**
     * 批量预测
     */
    public List<PredictResult> predictBatch(List<String> texts) {
        return texts.stream()
                .map(this::predict)
                .toList();
    }

    /**
     * 检查模型是否可用
     */
    public boolean isAvailable() {
        return available;
    }

    @Data
    public static class PredictResult {
        private final String label;
        private final double confidence;

        public PredictResult(String label, double confidence) {
            this.label = label;
            this.confidence = confidence;
        }
    }
}
