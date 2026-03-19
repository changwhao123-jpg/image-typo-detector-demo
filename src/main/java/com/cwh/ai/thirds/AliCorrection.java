package com.cwh.ai.thirds;

/**
 * @Author: chudongfeng
 * @Date: 2024/7/18 4:45 PM
 */
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.profile.DefaultProfile;
import com.aliyuncs.alinlp.model.v20200629.GetEcChGeneralRequest;
import com.aliyuncs.alinlp.model.v20200629.GetEcChGeneralResponse;
import com.cwh.ai.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AliCorrection {
    private static final Logger log = LoggerFactory.getLogger(AliCorrection.class);
    private static String accessKeyId = "";
//            System.getenv("NLP_AK_ENV");
    private static String accessKeySecret = "";
//        System.getenv("NLP_SK_ENV");
    private static String regionId = "cn-hangzhou"; // Region ID

    private static IAcsClient client;

    static {
        log.info("accessKeyId: {}", accessKeyId);
        log.info("accessKeySecret: {}", accessKeySecret != null ? "******" : null); // 为了安全，不打印Secret
        DefaultProfile profile = DefaultProfile.getProfile(regionId, accessKeyId, accessKeySecret);
        client = new DefaultAcsClient(profile);
    }

    public static List<Map<String, Object>> getCorrectResult(String text) throws Exception {
        List<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();
        int startIndex = 0;

        log.info("getCorrectResult text:{}", text.length());
        //阿里文本长度最大128
        List<String> splitList = splitText(text, 128);
        for (String splitText : splitList) {
            JSONObject respObj = correct(splitText);
            log.info("respObj:{}", respObj);
            JSONObject result = respObj.getJSONObject("result");
            List<Object> edits = result.getJSONArray("edits").toJavaList(Object.class);
            for (Object editObj : edits) {
                JSONObject edit = (JSONObject) editObj;
                Map<String, Object> editMap = new HashMap<String, Object>();
                editMap.put("tgt", edit.getString("tgt"));
                editMap.put("src", edit.getString("src"));
                editMap.put("index", edit.getInteger("pos") + startIndex);
                ret.add(editMap);
            }
            startIndex += splitText.length();
        }
        return ret;
    }

    private static List<String> splitText(String text, int maxLength) {
        Pattern pattern = Pattern.compile("([。！!？?;；,，])");
        Matcher matcher = pattern.matcher(text);

        List<String> sentences = new ArrayList<String>();
        int lastEnd = 0;
        while (matcher.find()) {
            sentences.add(text.substring(lastEnd, matcher.end()));
            lastEnd = matcher.end();
        }

        if (lastEnd != text.length()){
            sentences.add(text.substring(lastEnd, text.length()));
        }

        if (sentences.size() == 0){
            sentences.add(text);
        }

        List<String> groups = new ArrayList<String>();
        List<String> currentGroup = new ArrayList<String>();
        int currentLength = 0;

        for (String sentence : sentences) {
            int sentenceLength = sentence.length();
            if (sentenceLength >= maxLength) {
                System.out.println("Error text: " + sentence);
            }
            if (currentLength + sentenceLength <= maxLength) {
                currentGroup.add(sentence);
                currentLength += sentenceLength;
            } else {
                groups.add(joinList(currentGroup));
                currentGroup = new ArrayList<String>(Collections.singletonList(sentence));
                currentLength = sentenceLength;
            }
        }

        if (!currentGroup.isEmpty()) {
            groups.add(joinList(currentGroup));
        }

        return groups;
    }

    private static String joinList(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String str : list) {
            sb.append(str);
        }
        return sb.toString();
    }

    private static JSONObject correct(String text) throws Exception {
        log.info("correct text:{}", text);
        String md5 = Utils.getMd5(text);
        String directoryPath = "cache/ali";
        String filePath = directoryPath + "/" + md5;

        log.info("correct filePath:{}", filePath);
        File file = new File(filePath);
        if (file.exists()) {
            String fileContent = new String(Files.readAllBytes(Paths.get(filePath)));
            log.info("correct fileContent:{}", fileContent);
            return JSON.parseObject(fileContent);
        } else {
            try {
                log.info("correct request");
                GetEcChGeneralRequest request = new GetEcChGeneralRequest();
                request.setServiceCode("alinlp");
                request.setText(text);
                log.info("correct request:{}", request);

                GetEcChGeneralResponse response = client.getAcsResponse(request);
                log.info("correct response:{}", response);

                // 如果响应为空，增加日志
                if (response == null) {
                    log.warn("Received null response");
                    return new JSONObject(); // 避免返回空对象, 你可以根据情况处理
                }

                String responseData = response.getData();
                log.info("correct responseData:{}", responseData);

                Thread.sleep(50); //限制并发

                Path dirPath = Paths.get(directoryPath);
                if (Files.notExists(dirPath)) {
                    Files.createDirectories(dirPath);
                }

                Files.write(Paths.get(filePath), responseData.getBytes());

                JSONObject data = JSON.parseObject(responseData);
                log.info("correct data:{}", data);
                return data;
            } catch (Exception e) {
                // 捕获异常并添加日志
                log.error("Exception when calling AliNLP service", e);
                throw e; // 重新抛出异常
            }
        }
    }


    public static void main(String[] args) throws Exception {
        String text = "";
        List<Map<String, Object>> corrections = getCorrectResult(text);
        log.info("corrections:{}", corrections);
        for (Map<String, Object> edit : corrections) {
            String tgt = (String) edit.get("tgt");
            String src = (String) edit.get("src");
            int pos = (int) edit.get("index");
            String rawText = text.substring(Math.max(0, pos - 20), pos) + text.charAt(pos) + "[" + src + "=>" + tgt + "]" + text.substring(pos + 1, Math.min(text.length(), pos + 20));
            System.out.println(rawText);
        }
    }
}

