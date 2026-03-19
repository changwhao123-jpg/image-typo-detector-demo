package com.cwh.ai;

import com.cwh.ai.thirds.GptCorrection;
import com.cwh.ai.thirds.OCRProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 测试使用
 * 时间 2026/3/16
 *
 * @author changweihao
 */
public class Core {

    private static final Logger log = LoggerFactory.getLogger(Core.class);

    /**
     * 1、返回类型必须是：List<Models.CorrectionResult>
     * 2、返回结果的长度和imageDatas相等
     * 3、返回结果的顺序和imageDatas一致
     */
    public static List<Models.CorrectionResult> core(List<Models.ImageData> imageDatas) {
        List<Models.CorrectionResult> corrections = new ArrayList<>();
        for (int index = 0; index < imageDatas.size(); index++) {
            log.info("core start index:{}", index);
            Models.ImageData imageData = imageDatas.get(index);
            log.info("imageData:{}", imageData);
            corrections.add(baseline(imageData));
            log.info("corrections:{}", corrections);

            //非必需，这里是把处理进度写到progress文件中, 会在页面实时展示
            try (FileWriter writer = new FileWriter(Const.progress_file)) {
                writer.write("当前处理INDEX-" + index + " 完成" + (100 * (index + 1) / imageDatas.size()) + "%");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return corrections;
    }

    /**
     * 这里仅做一种示例，参赛者可以选择其他OCR或文本纠错工具。
     *
     * @param imageData
     * @return
     */
    public static Models.CorrectionResult baseline(Models.ImageData imageData) {
        List<Map.Entry<String, double[]>> ocrResult;

        try {
            ocrResult = OCRProcessor.getOCRResult(imageData.getUrl());
        } catch (Exception e) {
            ocrResult = new ArrayList<>();
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, double[]> entry : ocrResult) {
            text.append(entry.getKey());
        }
//        writeToFile(text.toString());
//        System.out.println("ocr result:" + text);
//        List<Map<String, Object>> correctResult = null;
        List<Map<String, Object>> correctResult1 = null;
        try {
//            correctResult1 = AliCorrection.getCorrectResult(text.toString());
            correctResult1 = GptCorrection.getCorrectResult(text.toString());
        } catch (Exception e) {
//            correctResult = new ArrayList<>();
            correctResult1 = new ArrayList<>();
        }
//        log.info("correct result:{}", correctResult);
        log.info("correct result:{}", correctResult1);
        List<Models.ModelPredictedCorrection> corrections = new ArrayList<>();
//        List<Models.ModelPredictedCorrection> corrections1 = new ArrayList<>();

        try {
        for (Map<String, Object> one : correctResult1) {
            int index = (int) one.get("index");
            String targetSrc = (String) one.get("src");
            double[] coordinates = null;

            // 检查当前索引位置
            if (ocrResult.get(index).getKey().equals(targetSrc)) {
                coordinates = ocrResult.get(index).getValue();
            } else {
                // 检查前一个位置
                if (index > 0 && ocrResult.get(index - 1).getKey().equals(targetSrc)) {
                    coordinates = ocrResult.get(index - 1).getValue();
                }
                // 检查后一个位置
                else if (index < ocrResult.size() - 1 && ocrResult.get(index + 1).getKey().equals(targetSrc)) {
                    coordinates = ocrResult.get(index + 1).getValue();
                } else {
                    // 查找离目标位置最近的匹配项
                    int closestIndex = -1;
                    double minDistance = Double.MAX_VALUE;
                    for (int i = 0; i < ocrResult.size(); i++) {
                        if (ocrResult.get(i).getKey().equals(targetSrc)) {
                            double distance = Math.abs(i - index);
                            if (distance < minDistance) {
                                minDistance = distance;
                                closestIndex = i;
                            }
                        }
                    }
                    if (closestIndex != -1) {
                        coordinates = ocrResult.get(closestIndex).getValue();
                    }
                }
            }

            if (coordinates != null) {
                double x = coordinates[0];
                double y = coordinates[1];

                Models.ModelPredictedCorrection correction = new Models.ModelPredictedCorrection(
                        new Models.Point(x, y),
                        targetSrc,
                        (String) one.get("tgt")
                );
                log.info("correction:{}", correction);
                corrections.add(correction);
            } else {
                log.warn("No matching coordinates found for src: {}", targetSrc);
            }
        }
        } catch (Exception e) {
            log.info("coordinates result error:{}", e.toString());
        }

        log.info("corrections1:{}", corrections);
        return new Models.CorrectionResult(imageData.getUrl(), corrections);
//        return null;
    }

    public static void writeToFile(String content) {
        try {
            String md5 = Utils.getMd5(content);
            String directoryPath = "cache/ocr/result";
            String filePath = directoryPath + "/" + md5;
            // 检查并创建目录
            createDirectories(directoryPath);
            log.info("writeToFile filePath:{}", filePath);
            Files.write(Paths.get(filePath), content.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            log.info("write to file error：{}", e.toString());
        }
    }
    private static void createDirectories(String directoryPath) throws IOException {
        Path path = Paths.get(directoryPath);
        if (Files.notExists(path)) {
            Files.createDirectories(path);
        }
    }
}
