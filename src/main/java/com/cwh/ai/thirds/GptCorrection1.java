package com.cwh.ai.thirds;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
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
import java.util.Scanner;

public class GptCorrection1 {
    private static final Logger log = LoggerFactory.getLogger(GptCorrection1.class);
    private static String apiKey;

    public static void initialize(String inputApiKey) {
        apiKey = inputApiKey;
        log.info("API key has been set.");

        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalArgumentException("Please provide a valid OpenAI API key.");
        }
    }

    public static List<Map<String, String>> getCorrectResult(String text) throws Exception {
        List<Map<String, String>> ret = new ArrayList<>();
        int startIndex = 0;

        log.info("getCorrectResult text: {}", text.length());
        // 最大文本长度
        List<String> splitList = splitText(text, 256); // GPT-3对输入文本长度有较大的限制，具体可查看API文档
        for (String splitText : splitList) {
            JSONObject respObj = correct(splitText);
            log.info("respObj: {}", respObj);
            JSONArray choicesArray = respObj.getJSONArray("choices");
            JSONObject firstChoiceObject = choicesArray.getJSONObject(0);
            String corrected_text = firstChoiceObject.getString("text");

            Map<String, String> resultMap = new HashMap<>();
            resultMap.put("corrected_text", corrected_text);
            ret.add(resultMap);

            startIndex += splitText.length();
        }
        return ret;
    }

    private static List<String> splitText(String text, int maxLength) {
        Pattern pattern = Pattern.compile("([。！!？?;；,，])");
        Matcher matcher = pattern.matcher(text);

        List<String> sentences = new ArrayList<>();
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

        List<String> groups = new ArrayList<>();
        List<String> currentGroup = new ArrayList<>();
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
                currentGroup = new ArrayList<>(Collections.singletonList(sentence));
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
        log.info("correct text: {}", text);
        String md5 = Utils.getMd5(text);
        String directoryPath = "cache/gpt3";
        String filePath = directoryPath + "/" + md5;

        log.info("correct filePath: {}", filePath);
        File file = new File(filePath);
        if (file.exists()) {
            String fileContent = new String(Files.readAllBytes(Paths.get(filePath)));
            log.info("correct fileContent: {}", fileContent);
            return JSON.parseObject(fileContent);
        } else {
            try {
                log.info("correct request");
                String prompt = "Correct the following text: " + text;
                JSONObject requestBody = new JSONObject();
                requestBody.put("model", "gpt-3.5-turbo");
                requestBody.put("prompt", prompt);
                requestBody.put("temperature", 0.0);
                requestBody.put("max_tokens", 256);

                // 调用OpenAI API
                String responseStr = Utils1.post("https://api.openai.com/v1/completions", apiKey, requestBody);
                log.info("correct response: {}", responseStr);

                JSONObject response = JSON.parseObject(responseStr);

                Thread.sleep(50); //限制并发

                Path dirPath = Paths.get(directoryPath);
                if (Files.notExists(dirPath)) {
                    Files.createDirectories(dirPath);
                }

                Files.write(Paths.get(filePath), responseStr.getBytes());

                JSONObject data = response;
                log.info("correct data: {}", data);
                return data;
            } catch (Exception e) {
                log.error("Exception when calling OpenAI service", e);
                throw e;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Please enter your OpenAI API key: ");
        String inputApiKey = scanner.nextLine();
        initialize(inputApiKey);

        String text = "星期六9月8日晴今天是自从开学以来的第一个双休日,我们可都是非常期待这一个假期的,在学校里呆了整整一个星期,终于回家了,好开心啊!而且这次的作业也挺少的。今天早上虽说不用早起去上学,但我也还是很早就起来了,可能是因为前几天在学校时总是起的很早的缘故吧,已经习惯每天早起了。今天早上我起来后,洗漱完我就去写作业了,当我刚刚写完英语作业的时候,妈妈对我说: “你带你小妹妹去你奶奶家玩儿会去,让我自己在家清静一会儿,最好等你们吃完午饭再回来。” 我说: “那万一她刚到奶奶家就吵着要回来那该怎么办啊?” 妈妈却说: “那就是你的事了,你自己看着办,别问我。” 然后我只好认命的带她去奶奶家了,果然,在奶奶家还没呆了有十分钟呢,她就要嚷嚷着要回家。我哄了她大半天才哄住她,可又没过几分钟她又对我说: “姐姐,我要吃饼干。” 这可又把我给难坏了,无论我怎么哄她都不行,还我想想去森森草草的啊! 布满该怎么哭开了,烦死我了快。还好过了一会儿爸爸就办了,照顾妹妹好辛苦啊!";
        List<Map<String, String>> corrections = getCorrectResult(text);
        for (Map<String, String> edit : corrections) {
            String correctedText = edit.get("corrected_text");
            System.out.println("原始文本: " + text);
            System.out.println("纠正后文本: " + correctedText);
        }

        scanner.close();
    }
}
