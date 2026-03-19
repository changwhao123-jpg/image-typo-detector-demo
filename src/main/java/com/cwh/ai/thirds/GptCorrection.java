package com.cwh.ai.thirds;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import com.cwh.ai.Utils;
import com.cwh.ai.gptJava.AzureGptUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.File;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 时间 2026/3/16
 *
 * @author changweihao
 */
public class GptCorrection {
    private static final Semaphore semaphore = new Semaphore(5); // 5 是允许的最大并发线程数量
    private static final Logger log = LoggerFactory.getLogger(GptCorrection.class);

    public static List<Map<String, Object>> getCorrectResult(String text) throws Exception {
        List<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();
        int startIndex = 0;

        log.info("getCorrectResult text:{}", text.length());
        List<String> splitList = splitText(text, 64);
        for (String splitText : splitList) {
            String corrected_text = splitText.replace("/", "");
            JSONObject respObj = correct(corrected_text);
            log.info("respObj:{}", respObj);
            JSONObject result = respObj.getJSONObject("result");
            List<Object> edits = result.getJSONArray("edits").toJavaList(Object.class);
            for (Object editObj : edits) {
                int index = 0;
                JSONObject edit = (JSONObject) editObj;
                Map<String, Object> editMap = new HashMap<String, Object>();
                String tgt = edit.getString("tgt");
                String src = edit.getString("src");
                List<Map<String, String>> firstDifferences = findAllDifferences(tgt, src);
//                if (firstDifferences == null) {
//                    continue;
//                }
                for (Map<String, String> firstDifference : firstDifferences) {
                    String subText = splitText.substring(index);
                    index = subText.indexOf(edit.getString("src"));
                    if (index == -1) {
                        continue;
                    }
                    if (firstDifference.get("str1") == null){
                        continue;
                    }
                    Map<String, Object> editMap1 = new HashMap<String, Object>();
                    editMap1.put("tgt", firstDifference.get("str1"));
                    editMap1.put("src", firstDifference.get("str2"));
                    editMap1.put("index",  index + startIndex);
                    ret.add(editMap1);
                }
//                index = splitText.indexOf(edit.getString("src"));
//                editMap.put("tgt", firstDifference.get("str1"));
//                editMap.put("src", firstDifference.get("str2"));
//                editMap.put("index", index + startIndex);
//                ret.add(editMap);
            }
            startIndex += splitText.length();
        }
        return ret;
    }

    public static Map<String, String> findFirstDifference(String str1, String str2) {
        int minLength = Math.min(str1.length(), str2.length());

        for (int i = 0; i < minLength; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                Map<String, String> diffMap = new HashMap<>();
                diffMap.put("str1", String.valueOf(str1.charAt(i)));
                diffMap.put("str2", String.valueOf(str2.charAt(i)));
                return diffMap;
            }
        }

        // 如果遍历完仍无不同字符，检查字符串长度是否相同
        if (str1.length() != str2.length()) {
            Map<String, String> diffMap = new HashMap<>();
            diffMap.put("str1", str1.length() > minLength ? String.valueOf(str1.charAt(minLength)) : null);
            diffMap.put("str2", str2.length() > minLength ? String.valueOf(str2.charAt(minLength)) : null);
            return diffMap;
        }

        // 全部字符都相同，返回null
        return null;
    }

    public static List<Map<String, String>> findAllDifferences(String str1, String str2) {
        List<Map<String, String>> differences = new ArrayList<>();
        int minLength = Math.min(str1.length(), str2.length());

        for (int i = 0; i < minLength; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                Map<String, String> diffMap = new HashMap<>();
                diffMap.put("str1", String.valueOf(str1.charAt(i)));
                diffMap.put("str2", String.valueOf(str2.charAt(i)));
                differences.add(diffMap);
            }
        }

        // 如果一个字符串比另一个长，记录多出的字符
        if (str1.length() > minLength) {
            for (int i = minLength; i < str1.length(); i++) {
                Map<String, String> diffMap = new HashMap<>();
                diffMap.put("str1", String.valueOf(str1.charAt(i)));
                diffMap.put("str2", null);
                differences.add(diffMap);
            }
        } else if (str2.length() > minLength) {
            for (int i = minLength; i < str2.length(); i++) {
                Map<String, String> diffMap = new HashMap<>();
                diffMap.put("str1", null);
                diffMap.put("str2", String.valueOf(str2.charAt(i)));
                differences.add(diffMap);
            }
        }

        return differences;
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

        if (lastEnd != text.length()) {
            sentences.add(text.substring(lastEnd, text.length()));
        }

        if (sentences.size() == 0) {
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
        log.info("GptCorrection correct text:{}", text);
        String md5 = Utils.getMd5(text);
        String directoryPath = "cache/gpt";
        String filePath = directoryPath + "/" + md5;

        log.info("GptCorrection correct filePath:{}", filePath);
        File file = new File(filePath);
        if (file.exists()) {
            String fileContent = new String(Files.readAllBytes(Paths.get(filePath)));
            log.info("GptCorrection correct fileContent:{}", fileContent);
            return JSON.parseObject(fileContent);
        } else {
            String correct = "";
            try {
                semaphore.acquire(); // 获取信号量
                 correct = AzureGptUtils.getCorrect(text);
                log.info("GptCorrection correct responseData:{}", correct);

                Path dirPath = Paths.get(directoryPath);
                if (Files.notExists(dirPath)) {
                    Files.createDirectories(dirPath);
                }

                Files.write(Paths.get(filePath), correct.getBytes());

                JSONObject data = JSON.parseObject(correct);
                log.info("correct data:{}", data);
                return data;
            } catch (Exception e) {
                // 捕获异常并添加日志
                log.error("Exception when calling GptCorrection service，e:{} correct:{}", e.toString() ,correct);
            } finally {
                semaphore.release(); // 释放信号量
                Thread.sleep(1000); // 仍然可以保持每次请求后的微小延迟
            }
        }
        return null;
    }


    public static void main(String[] args) {
        try {
            GptCorrection caller = new GptCorrection();
            String text = "待纠错的文本";
            List<Map<String, Object>> corrections = caller.getCorrectResult(text);
            for (Map<String, Object> correction : corrections) {
                System.out.println(correction);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

