package com.cwh.ai.thirds;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.AbstractMap;

public class OCRProcessor {

    private static final Logger log = LoggerFactory.getLogger(OCRProcessor.class);

    public static List<Map.Entry<String, double[]>> getOCRResult(String imageUrl) throws IOException {
        List<Map.Entry<String, double[]>> words = new ArrayList<>();
        String cacheFile = imageUrl.substring(imageUrl.lastIndexOf('/') + 1, imageUrl.lastIndexOf('.'));
        String cacheDirPath = "cache/ocr/";
        String cacheFilePath = cacheDirPath + cacheFile;

        JSONArray resJson = null;
        File file = new File(cacheFilePath);
        if (file.exists()) {
            String fileContent = new String(Files.readAllBytes(Paths.get(cacheFilePath)));
            resJson = JSONArray.parseArray(fileContent);

        } else {
            resJson = getFromApi(new JSONObject()
                            .fluentPut("request_id", System.currentTimeMillis() + "_competition")
                            .fluentPut("image_url", imageUrl)
                            .fluentPut("ocr_flag", "BaiduOCR")
                            //.fluentPut("ocr_flag", "SelfOCR")
                            .fluentPut("scene", "Normal"),
                    "https://ocr-general-ai.baijia.com/EssayStucture");

            Path dirPath = Paths.get(cacheDirPath);
            if (Files.notExists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            Files.write(Paths.get(cacheFilePath), resJson.toJSONString().getBytes());
        }

        for (int i = 0; i < resJson.size(); i++) {
            JSONObject line = resJson.getJSONObject(i);

            if (!line.getString("type").equals("hand")) continue; // 手写体

            JSONArray chars = line.getJSONArray("chars");
            for (int j = 0; j < chars.size(); j++) {
                JSONObject e = chars.getJSONObject(j);
                String character = e.getString("char");

                List<int[]> poly = new ArrayList<>();
                JSONArray polyArray = e.getJSONArray("poly");
                for (int k = 0; k < polyArray.size(); k++) {
                    JSONArray point = polyArray.getJSONArray(k);
                    poly.add(new int[]{point.getIntValue(0), point.getIntValue(1)});
                }

                try {
                    double[] centroid = calculateCentroid(poly);
                    words.add(new AbstractMap.SimpleEntry<>(character, centroid));
                } catch (Exception ex) {
                    log.warn("calculateCentroid error e:{}",e);
                }
            }
        }

        return words;
    }

    /**
     * 字的中心点坐标
     * @param poly
     * @return
     */
    public static double[] calculateCentroid(List<int[]> poly) {
        if (poly == null || poly.size() != 4) {
            throw new IllegalArgumentException("poly必须包含四个点");
        }

        // 使用流式计算坐标和
        int xSum = poly.stream().mapToInt(point -> point[0]).sum();
        int ySum = poly.stream().mapToInt(point -> point[1]).sum();

        // 计算平均值
        double centroidX = xSum / 4.0;
        double centroidY = ySum / 4.0;

        return new double[]{centroidX, centroidY};
    }

    public static JSONArray getFromApi(JSONObject requestData, String urlString) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json; utf-8");

        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = requestData.toJSONString().getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == 200) {
            String response = readStream(connection);
            JSONObject responseJson = JSON.parseObject(response);
            return responseJson.getJSONObject("result").getJSONArray("data");
        } else {
            System.err.println("Error during API call: " + connection.getResponseMessage());
            return new JSONArray();
        }
    }

    private static String readStream(HttpURLConnection connection) throws IOException {
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }
        return response.toString();
    }

    public static void main(String[] args) {
        String imageUrl = "https://img.gsxservice.com/2530675892_dt3zbid3.jpg";
        try {
            List<Map.Entry<String, double[]>> res = getOCRResult(imageUrl);
            for (Map.Entry<String, double[]> entry : res) {
                System.out.println("Character: " + entry.getKey() + ", Centroid: (" + entry.getValue()[0] + ", " + entry.getValue()[1] + ")");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}


