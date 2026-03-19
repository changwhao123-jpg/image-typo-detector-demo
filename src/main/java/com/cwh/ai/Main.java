package com.cwh.ai;

import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 测试使用
 * 时间 2026/3/16
 *
 * @author changweihao
 */
public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("main start");
        log.info("args:{}", Arrays.toString(args));
        //存放验证集的路径
        String dataPath = args[0];
        //是否计算得分
        boolean eval = Boolean.parseBoolean(args[1]);
        //是否把计算结果画到图片上
        boolean keepImage = Boolean.parseBoolean(args[2]);

        try {
             // 加载验证集
            List<Models.ImageData> imageDatas = Utils.loadImageDataFromJson(dataPath);

            // 核心逻辑
            List<Models.CorrectionResult> correctionResults = Core.core(imageDatas);
            log.info("correctionResults.size:{}", correctionResults.size());
            assert correctionResults.size() == imageDatas.size();

            // 计算得分
            if (eval) {
                float score = Evaluation.calculateScore(imageDatas, correctionResults);
                log.info("evaluation score:{}", score);
            }

            //  计算结果画到图片上，方便对比（绿框-验证集、红圈-你的计算结果）
            if (keepImage) {
                log.info("keepImage start");
                for (int idx = 0; idx < imageDatas.size(); idx++) {
                    Models.ImageData imageData = imageDatas.get(idx);
                    Models.CorrectionResult correctionResult = correctionResults.get(idx);
                    BufferedImage img = Utils.drawImg(correctionResult, imageData);

                    File outputfile = new File("image" + File.separator + "_cache" + File.separator + String.format("%03d.jpg", idx));
                    outputfile.getParentFile().mkdirs();
                    try {
                        ImageIO.write(img, "jpg", outputfile);
                    } catch (IOException e) {
                        log.error("ImageIO.write exception", e);
                    }
                }
            }

            /**
             * 计算结果写到output文件
             */
            List<List<JSONObject>> jsonData = Utils.convertToJson(correctionResults);
            Utils.writeToJsonFile(jsonData, Const.output_file);
            log.info("main over");
        } catch (Exception e) {
            log.error("main run exception", e);
            try (FileWriter fw = new FileWriter("error", true)) {
                fw.write("代码运行失败:" + e.getMessage() + "\n");
            } catch (IOException ioe) {
                log.error("fw.write exception", ioe);
            }
        }
    }

}
