package com.cwh.ai;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author: chudongfeng
 * @Date: 2024/7/18 5:21 PM
 */
public class Models {
    @Data
    @NoArgsConstructor
    public static class Point {
        private Double x;
        private Double y;

        public Point(Double x, Double y) {
            this.x = x;
            this.y = y;
        }
    }

    @Data
    @NoArgsConstructor
    public static class Box {
        private Point topLeft;
        private Point bottomRight;

        public Box(Point topLeft, Point bottomRight) {
            this.topLeft = topLeft;
            this.bottomRight = bottomRight;
        }
    }

    @Data
    @NoArgsConstructor
    public static class HumanLabeledCorrection {
        private Box box;
        private String ocrCharacter = "";
        private String correctedCharacter = "";

        public HumanLabeledCorrection(Box box, String ocrCharacter, String correctedCharacter) {
            this.box = box;
            this.ocrCharacter = ocrCharacter;
            this.correctedCharacter = correctedCharacter;
        }
    }

    @Data
    @NoArgsConstructor
    public static class ImageData {
        private String url;
        private List<HumanLabeledCorrection> humanLabeledCorrections;

        public ImageData(String url, List<HumanLabeledCorrection> humanLabeledCorrections) {
            this.url = url;
            this.humanLabeledCorrections = humanLabeledCorrections;
        }
    }

    @Data
    @NoArgsConstructor
    public static class ModelPredictedCorrection {
        private Point point;
        private String ocrCharacter = "";
        private String correctedCharacter = "";

        public ModelPredictedCorrection(Point point, String ocrCharacter, String correctedCharacter) {
            this.point = point;
            this.ocrCharacter = ocrCharacter;
            this.correctedCharacter = correctedCharacter;
        }
    }

    @Data
    @NoArgsConstructor
    public static class CorrectionResult {
        private String url;
        private List<ModelPredictedCorrection> corrections;

        public CorrectionResult(String url, List<ModelPredictedCorrection> corrections) {
            this.url = url;
            this.corrections = corrections;
        }
    }
}

