# 图片错别字检测纠正 image typo detector demo
本项目提供 baseline 方案，使用自研 OCR 和阿里文本纠错技术。

## 前置条件

本 Demo 项目依赖阿里文本纠错，如果想跑通需要阿里的 AK/SK，可以通过以下三种途径获取：

1. 找 @李全恩
2. 自己找公司运维值班伙伴申请
3. 个人去申请一个阿里账号（50 万字符的免费额度）

## 操作步骤

1. 克隆该项目：
   ```git clone git@git.baijia.com:chudongfeng/image-typo-detector-java-demo.git```

2. 创建自己的参赛项目：
   ```修改pom文件里的<artifactId>和<name>标签，保证唯一性```

3. 通知@李全恩，告知你们的队名和项目的 Git 地址。

4. 参赛git项目可见行级别设置为public

5. 主要实现 com.cwh.ai.Core.core方法。



## 运行命令

1. 下载验证集到本地

2. 进入到项目根目录运行下面的命令：
   ```
   //设置环境变量
   export NLP_AK_ENV=xxx
   export NLP_SK_ENV=xxx
   
   mvn clean package
   //运行jar包（带三个参数，验证集文件地址、是否计算得分、是否画图）
   java -jar target/app.jar /Users/mac/Desktop/typo2/dataset/checkData.json true true
   ```
3. 采用上面的方式，运行结果都存储在target目录下(image文件夹下存放对比图片、progress进度、output输出结果）


## 输出说明

1. 最终结果写到本地名称为output的文件中，方便自动评估。确保 `result` 列表的长度必须与输入图片的数量一致。

   ```
   result = [
       # 第一张图片的处理结果 n1 个错别字
       [{"point":[x1, y1], "corrected_character":"换"}, {"point":[x2, y2], "corrected_character":"换"}, ...], 

       # 第二张图片的处理结果 n2 个错别字
       [{"point":[x1, y1], "corrected_character":"换"}, {"point":[x2, y2], "corrected_character":"换"}, ...],  
       ...
   ]
   ```

2. 如果想在页面上展示进度，可选择性地将进度写到 `progress` 文件中（非必须）。

## 许可证

本项目遵循 MIT 许可证。详细内容请参照 [LICENSE](LICENSE) 文件。
