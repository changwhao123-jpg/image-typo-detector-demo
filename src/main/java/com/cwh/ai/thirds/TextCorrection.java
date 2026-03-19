package com.cwh.ai.thirds;

/**
 * @Author: chudongfeng
 * @Date: 2024/7/18 4:45 PM
 */

import com.google.gson.Gson;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

@Slf4j
public class TextCorrection {


        public static void main(String[] args) throws Exception {
            String textToCorrect = "今天新情很好";
            String correctedText = correctText(textToCorrect);
            System.out.println("Corrected Text: " + correctedText);
        }

        public static String correctText(String text) throws Exception {
            String url = "http://localhost:5000/correct";
            URL obj = new URL(url);
            HttpURLConnection con = (HttpURLConnection) obj.openConnection();

            // 设置请求头
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");

            // 构建 JSON 请求体
            String jsonInputString = "{\"text\": \"" + text + "\"}";

            // 发送 POST 请求
            con.setDoOutput(true);
            try(OutputStream os = con.getOutputStream()) {
                byte[] input = jsonInputString.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            // 读取响应
            int responseCode = con.getResponseCode();
            StringBuilder response = new StringBuilder();
            try(BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), "utf-8"))) {
                String responseLine = null;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
            }

            // 提取纠错后的文本
            String responseJson = response.toString();
            String correctedText = extractCorrectedText(responseJson);
            return correctedText;
        }

        private static String extractCorrectedText(String json) {
            // 简单的 JSON 解析来提取纠错后的文本
            int start = json.indexOf("corrected_text\":\"") + "corrected_text\":\"".length();
            int end = json.indexOf("\",\"details\"");
            return json.substring(start, end);
        }
}

