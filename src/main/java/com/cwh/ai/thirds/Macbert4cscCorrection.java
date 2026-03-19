package com.cwh.ai.thirds;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Macbert4cscCorrection {

        public static void main(String[] args) {
            try {
                String textToCorrect = "今天新情很好";

                // 构建Python命令
                ProcessBuilder processBuilder = new ProcessBuilder("/Users/mac/IdeaProjects/image-typo-detector-java-demo/venv2/bin/python", "correct_text.py", textToCorrect);
                Process process = processBuilder.start();

                // 获取Python脚本的标准输出
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder output = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line);
                }

                // 获取Python脚本的标准错误输出
                BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                StringBuilder errorOutput = new StringBuilder();
                while ((line = errorReader.readLine()) != null) {
                    errorOutput.append(line);
                }

                // 打印结果和错误信息
                System.out.println("Original Text: " + textToCorrect);
                System.out.println("Corrected Text: " + output.toString());
                if (errorOutput.length() > 0) {
                    System.err.println("Python script errors: " + errorOutput.toString());
                }

                reader.close();
                errorReader.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

}
