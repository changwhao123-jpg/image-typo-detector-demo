package com.cwh.ai;

/**
 * 测试使用
 * 时间 2026/3/16
 *
 * @author changweihao
 */

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Map;

public class Utils {
    private static final Logger log = LoggerFactory.getLogger(Utils.class);

    /**
     * 加载数据集
     *
     * @param filePath
     * @return
     * @throws IOException
     */
    public static List<Models.ImageData> loadImageDataFromJson(String filePath) throws IOException {
        String content = new String(Files.readAllBytes(Paths.get(filePath)), "UTF-8");
        JSONArray dataArray = JSON.parseArray(content);

        List<Models.ImageData> imageDatas = new ArrayList<>();
        for (Object itemObject : dataArray) {
            JSONObject item = (JSONObject) itemObject;
            JSONArray correctionsArray = item.getJSONArray("human_labeled_corrections");
            List<Models.HumanLabeledCorrection> humanLabeledCorrections = new ArrayList<>();

            for (Object correctionObject : correctionsArray) {
                JSONObject correctionNode = (JSONObject) correctionObject;

                JSONArray boxArray = correctionNode.getJSONArray("box");
                Models.Point topLeft = new Models.Point(
                        boxArray.getJSONArray(0).getDoubleValue(0),
                        boxArray.getJSONArray(0).getDoubleValue(1)
                );

                Models.Point bottomRight = new Models.Point(
                        boxArray.getJSONArray(1).getDoubleValue(0),
                        boxArray.getJSONArray(1).getDoubleValue(1)
                );

                Models.Box box = new Models.Box(topLeft, bottomRight);

                Models.HumanLabeledCorrection correction = new Models.HumanLabeledCorrection(
                        box,
                        correctionNode.getString("ocr_character"),
                        correctionNode.getString("corrected_character")
                );

                humanLabeledCorrections.add(correction);
            }

            Models.ImageData imageData = new Models.ImageData(
                    item.getString("image_url"),
                    humanLabeledCorrections
            );

            imageDatas.add(imageData);
        }

        return imageDatas;
    }

    /**
     * 将模型预测结果转为JSON兼容格式
     *
     * @param correctionResults
     * @return
     */
    public static List<List<JSONObject>> convertToJson(List<Models.CorrectionResult> correctionResults) {
        List<List<JSONObject>> jsonResult = new ArrayList<>();

        for (Models.CorrectionResult correctionResult : correctionResults) {
            List<JSONObject> imageResult = new ArrayList<>();
            for (Models.ModelPredictedCorrection correction : correctionResult.getCorrections()) {
                Map<String, Object> jsonItem = new HashMap<>();
                jsonItem.put("point", new Double[]{correction.getPoint().getX(), correction.getPoint().getY()});
                jsonItem.put("corrected_character", correction.getCorrectedCharacter());

                JSONObject jsonObject = new JSONObject(jsonItem);
                imageResult.add(jsonObject);
            }
            jsonResult.add(imageResult);
        }

        return jsonResult;
    }

    public static void writeToJsonFile(Object data, String filePath) {
        // 将数据转换为JSON字符串
        String jsonString = JSON.toJSONString(data, true);
        // 将JSON字符串写入文件
        try (FileWriter fileWriter = new FileWriter(filePath)) {
            fileWriter.write(jsonString);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    public static BufferedImage drawImg(Models.CorrectionResult correctionResult, Models.ImageData imageData) throws IOException {
        String fontPath = "SimHei.ttf";
        int fontSize = 20;
        double cmToPixels = 37.8;

        // Fetch image from URL
        BufferedImage img = fetchImageFromUrl(correctionResult.getUrl());

        Graphics2D draw = img.createGraphics();
        Font font = loadFont(fontPath, fontSize);
        if (font != null) {
            draw.setFont(font);
        }

        for (Models.ModelPredictedCorrection correction : correctionResult.getCorrections()) {
            drawCorrection(draw, correction, cmToPixels);
        }

        if (imageData != null) {
            BufferedImage img1 = fetchImageFromUrl(correctionResult.getUrl());

            Graphics2D draw1 = img1.createGraphics();
            if (font != null) {
                draw1.setFont(font);
            }

            for (Models.HumanLabeledCorrection correction : imageData.getHumanLabeledCorrections()) {
                drawHumanLabeledCorrection(draw1, correction);
            }

            int width = img.getWidth();
            int height = img.getHeight();
            BufferedImage newImg = new BufferedImage(width * 2, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = newImg.createGraphics();
            g2.drawImage(img1, 0, 0, null);
            g2.drawImage(img, width, 0, null);
            return newImg;
        }

        return img;
    }

    private static BufferedImage fetchImageFromUrl(String imageUrl) throws IOException {
        try (CloseableHttpClient httpclient = HttpClients.createDefault()) {
            HttpGet httpGet = new HttpGet(imageUrl);
            try (CloseableHttpResponse response = httpclient.execute(httpGet)) {
                HttpEntity entity = response.getEntity();
                if (entity != null) {
                    try (InputStream inputStream = entity.getContent()) {
                        return ImageIO.read(inputStream);
                    } finally {
                        EntityUtils.consume(entity);
                    }
                } else {
                    throw new IOException("Failed to fetch image");
                }
            }
        }
    }

    private static Font loadFont(String fontPath, int fontSize) {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, new File(fontPath)).deriveFont((float) fontSize);
        } catch (FontFormatException | IOException e) {
            return new Font("SansSerif", Font.PLAIN, fontSize);
        }
    }

    private static void drawCorrection(Graphics2D draw, Models.ModelPredictedCorrection correction, double cmToPixels) {
        double x = correction.getPoint().getX();
        double y = correction.getPoint().getY();
        double radius = cmToPixels * 2 / 3;  // Radius for 1 cm in pixels

        // Draw the circle
        draw.setColor(Color.RED);
        draw.setStroke(new BasicStroke(4));
        Ellipse2D circle = new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
        draw.draw(circle);

        // Draw the center point
        Ellipse2D centerPoint = new Ellipse2D.Double(x - 2, y - 2, 4, 4);
        draw.fill(centerPoint);

        // Draw the corrected text
        draw.drawString(correction.getOcrCharacter() + "=>" + correction.getCorrectedCharacter(), (float) (x + radius + 5), (float) (y - radius));
    }

    private static void drawHumanLabeledCorrection(Graphics2D draw, Models.HumanLabeledCorrection correction) {
        Models.Point topLeft = correction.getBox().getTopLeft();
        Models.Point bottomRight = correction.getBox().getBottomRight();

        // Draw the rectangle
        draw.setColor(Color.GREEN);
        draw.setStroke(new BasicStroke(2));
        draw.drawRect(topLeft.getX().intValue(), topLeft.getY().intValue(), bottomRight.getX().intValue() - topLeft.getX().intValue(), bottomRight.getY().intValue() - topLeft.getY().intValue());

        // Draw the corrected text
        draw.drawString(correction.getOcrCharacter() + "=>" + correction.getCorrectedCharacter(), bottomRight.getX().intValue(), topLeft.getY().intValue());
    }

    public static String getMd5(String str) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            byte[] bs = md5.digest(str.getBytes());
            StringBuilder sb = new StringBuilder(100);
            for (byte x : bs) {
                if ((x & 0xff) >> 4 == 0) {
                    sb.append("0").append(Integer.toHexString(x & 0xff));
                } else {
                    sb.append(Integer.toHexString(x & 0xff));
                }
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("getMd5 error str={}",str,e);
        }
        return str;
    }


}
