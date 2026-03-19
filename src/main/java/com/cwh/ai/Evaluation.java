package com.cwh.ai;

/**
 * @Author: chudongfeng
 * @Date: 2024/7/18 5:57 PM
 */
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class Evaluation {

    private static final Logger log = LoggerFactory.getLogger(Evaluation.class);

    public static boolean isPointInBox(Models.Point point, Models.Box box) {
        return (box.getTopLeft().getX() <= point.getX() && point.getX() <= box.getBottomRight().getX() &&
                box.getTopLeft().getY() <= point.getY() && point.getY() <= box.getBottomRight().getY());
    }

    public static boolean isSame(String t1, String t2) {
        try {
            t1 = t1.trim();
            Set<String> set = new HashSet<>();
            for (String e : t2.split(";")) {
                String trimmed = e.trim();
                if (!trimmed.isEmpty()) {
                    set.add(trimmed);
                }
            }
            return set.contains(t1);
        }catch (Exception e) {
            log.error("isSame error:{}", e.toString());
        }
        return false;
    }

    public static float calculateScore(List<Models.ImageData> imageDatas, List<Models.CorrectionResult> correctionResults) {
        if (correctionResults == null || correctionResults.isEmpty()) {
            return 0.0f;
        }

        double score = 0;
        int N = 0;

        for (int i = 0; i < imageDatas.size(); i++) {
            Models.ImageData imageData = imageDatas.get(i);
            Models.CorrectionResult corrections = correctionResults.get(i);

            List<Models.ModelPredictedCorrection> sortedCorrections = corrections.getCorrections();
            sortedCorrections.sort(Comparator.comparingDouble((Models.ModelPredictedCorrection e) -> e.getPoint().getX())
                    .thenComparingDouble(e -> e.getPoint().getY()));

            List<Models.HumanLabeledCorrection> actualErrors = imageData.getHumanLabeledCorrections();
            N += actualErrors.size();

            Set<Integer> matchedActualIndices = new HashSet<>();
            Set<Integer> matchedPredictedIndices = new HashSet<>();

            // 优先匹配纠正正确的
            for (int predIdx = 0; predIdx < sortedCorrections.size(); predIdx++) {
                Models.ModelPredictedCorrection predicted = sortedCorrections.get(predIdx);
                for (int actualIdx = 0; actualIdx < actualErrors.size(); actualIdx++) {
                    Models.HumanLabeledCorrection actual = actualErrors.get(actualIdx);
                    if (!matchedActualIndices.contains(actualIdx) && !matchedPredictedIndices.contains(predIdx)) {
                        if (isPointInBox(predicted.getPoint(), actual.getBox()) &&isSame(predicted.getCorrectedCharacter(),actual.getCorrectedCharacter())) {
                            score += 1.0;  // 位置和字符都正确
                            matchedActualIndices.add(actualIdx);
                            matchedPredictedIndices.add(predIdx);
                            break;
                        }
                    }
                }
            }

            // 然后匹配只有位置正确的
            for (int predIdx = 0; predIdx < sortedCorrections.size(); predIdx++) {
                Models.ModelPredictedCorrection predicted = sortedCorrections.get(predIdx);
                for (int actualIdx = 0; actualIdx < actualErrors.size(); actualIdx++) {
                    Models.HumanLabeledCorrection actual = actualErrors.get(actualIdx);
                    if (!matchedActualIndices.contains(actualIdx) && !matchedPredictedIndices.contains(predIdx)) {
                        if (isPointInBox(predicted.getPoint(), actual.getBox())) {
                            score += 0.7;  // 只有位置正确，字符不正确
                            matchedActualIndices.add(actualIdx);
                            matchedPredictedIndices.add(predIdx);
                            break;
                        }
                    }
                }
            }

            // 计算误检数量
            int falsePositives = sortedCorrections.size() - matchedPredictedIndices.size();
            score -= 0.25 * falsePositives;  // 对每个误检扣0.25分
        }

        float retScore = N != 0 ? (float) (score * 100 / N) : (float) score;
        return Math.round(retScore * 100) / 100.0f;  // 四舍五入保留两位小数
    }
}

