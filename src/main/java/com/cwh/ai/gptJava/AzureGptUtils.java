package com.cwh.ai.gptJava;


import com.aliyuncs.utils.StringUtils;
import com.cwh.ai.thirds.GptCorrection;
import com.cwh.ai.gptJava.azure.request.ToolsCallAiRequest;
import com.cwh.ai.gptJava.azure.request.ToolsCallMessageRequest;
import com.cwh.ai.gptJava.azure.response.ToolsCallAIResult;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.nio.charset.StandardCharsets;
import java.util.*;


public class AzureGptUtils {

    private static final Logger log = LoggerFactory.getLogger(GptCorrection.class);

    private final Integer maxTokens = 4096;
//    private static String gptTemplate = "你是一位经验丰富的语文老师，请你按以下流程，帮我完成结合语义的纠错:\n第一步:请你明白我的任务是找到错字和别字并进行改正，下面是错字和别字的定义错字:定义: 错字指的是由于笔误或打字错误，导致字符本身写错。不是一个正确的汉字。别字定义: 别字指的是误用其他正确的汉字来替代应该使用的汉字，通常会导致语义上的误解。例如： [我喜换你] 中“换”->“欢\"，请帮我找到错别字并改正，只标注出错字和别字就可以，不要过多标注，只标记单独的问题字并改正，同时要求不改变原义\n第二步:根据第一步加工后的内容，按照这个格式“{\"result\":{\"edits\":[呆=>待],\"source\":\"在学校里呆了整整一个星期。\",\"target\":\"在学校里待了整整一个星期。\"}”输出调整后的文字。\n输出要求：1、如果某项没有错别字，则不修改该项；2、输出前检查语义，保证语义和原文一致；3、请务必严格按以下格式输出不要输出信他文字，不要输出其他文字\n\"{\"result\":{\"edits\":[呆=>待],\"source\":\"在学校里呆了整整一个星期。\",\"target\":\"在学校里待了整整一个星期。\"}";
    private static final String gptTemplate = "请帮我检查以下内容是否包含中文词汇拼写错误，请不要检查我给你的文本中包含的拼音、英语字母、数字、人名字。请特别注意检查文本中的“的地得”的使用是否符合规范““的”：用于定语后，修饰名词或代词。“地”：用于状语后，修饰动词或形容词。“得”：用于动词或形容词后，修饰补语。”。此外要注意检查文本中关于“像象向”之间的使用正确与否，规则大概类似于：““像”：表示相似或比喻（表示相似性或形象化描述）。“向”：表示方向、趋向或目（表示动作、行为方向）。“象”：表示大象或现象（具体指代物体或现象）。例子：你像妈妈一样漂亮。他向北方走去。象群中的大象在喝水。这一现象向我们展示了自然的力量。”例如： [我把一根小草的叶子撕去了一半就在也没注意什么,第二次上体育课,] 中“在”->“再\"，请帮我找到错别字并改正，同时要求不改变原义，请不要改变作者原本的含义，只找出错别字，没有错误不要改正，没有错误不要改正，没有错误不要改正，尊重原文含义，尊重原文含义，在检错过程中注意“的地得”在中文语境中的用法，注意“的地得”在中文语境中的用法，最后按照这个格式“{\"result\":{\"edits\":[{\"tgt\":\"值\",\"pos\":23,\"src\":\"直\"}],\"source\":\"我的“漫画”老师我有许多的好老师,他们的优点都直得学习,是/他们告诉了我一个个做人的道理。\",\"target\":\"我的“漫画”老师我有许多的好老师,他们的优点都值得学习,是/他们告诉了我一个个做人的道理。\"}}”输出调整后的文字。输出要求：1、如果某项没有错别字，则不修改该项，尊重原文含义,不修改阿拉伯数字，不修改英文字母，不修改标点符号，不修改人名字，除非汉字有错误，有可能会把蜈蚣写成足吴足公，要找到类似的一个字写成两部分的错误并改正；2、输出前检查语义，保证语义和原文一致，优先尊重原文，优先尊重原文；3、请务必严格按以下格式输出错别字，不要输出不需要修改的文字，不要输出其它原文中的正确文字，当修改和不修改都正确的时候，优先保留原文，当词语使用不合适的时候，优先修改某个字让词语正确，不要轻易替换使用其他词语\"{\"result\":{\"edits\":[{\"tgt\":\"值\",\"pos\":23,\"src\":\"直\"}],\"source\":\"我的“漫画”老师我有许多的好老师,他们的优点都直得学习,是/他们告诉了我一个个做人的道理。\",\"target\":\"我的“漫画”老师我有许多的好老师,他们的优点都值得学习,是/他们告诉了我一个个做人的道理。\"}4、拒绝下面\"{\"result\":{\"edits\":[{\"tgt\":\"呼吸\",\"pos\":18,\"src\":\"呼息\"}],\"source\":\"将自己浮在了空中,哇!班里顿时安静的连呼息声都听的一清二楚。\",\"target\":\"将自己浮在了空中,哇!班里顿时安静的连呼吸声都听的一清二楚\"}，因为呼吸的呼不是错字，所以按照要求不用展示，其它和错字相邻的正确字也一样不用展示，谢谢。";
//    private static String gptTemplate =
//        "目标：识别并更正中文文本中的拼写错误。输入：提供一段包含潜在拼写错误的中文文本。输出：返回一个 JSON 对象，包含拼写错误更正的详细信息和修改后的文本。" +
//                "示例输入和输出：输入：{\"我把一根小草的叶子撕去了一半就在也没注意什么,第二次上体育课,\"}期望输出：{\"result\": {\"edits\": [{\"tgt\": \"再\",\"pos\": 19,\"src\": \"在\"}]," +
//                "\"source\": \"我把一根小草的叶子撕去了一半就在也没注意什么,第二次上体育课,\"," +
//                "\"target\": \"我把一根小草的叶子撕去了一半就再也没注意什么,第二次上体育课,\"" +
//               "输出格式说明：" +
//                "result: 主对象，包含以下字段：" +
//                "edits: 编辑列表，列出所有检测到的拼写错误和修正信息，如果没有错误则返回空列表。" +
//                "每个编辑对象包含：" +
//                "tgt: 修正后的正确文字。" +
//                "pos: 错误文字在原始文本中的位置索引（基于0的位置）。" +
//                "src: 输入文本中的错误文字。" +
//                "source: 原始输入文本。" +
//                "target: 修改后的文本。" +
//                "注意事项：" +
//                "确保所有拼写修正后的文本语义与原文一致。" +
//                "如果没有拼写错误，edits 应为空列表，但仍应返回 source 和 target";

    private static final String chatGptUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";

    private static final String gptKey = "sk-44e351673b3245168dd7d9dd41fa1372";

    private static String method = "/chat/completions";

    /**
     * 发送请求
     *
     */
    public ToolsCallAIResult sendGptRequest(String url, String gptKey, ToolsCallAiRequest request) {
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost(url);

            // 设置请求头
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setHeader("api-key", gptKey);

            // 设置请求体
            String jsonBody = com.alibaba.fastjson.JSON.toJSONString(request);
            httpPost.setEntity(new StringEntity(jsonBody, StandardCharsets.UTF_8));

            // 配置超时时间
            RequestConfig config = RequestConfig.custom()
                    .setConnectTimeout(5000)
                    .setSocketTimeout(30000)
                    .build();
            httpPost.setConfig(config);

            // 执行请求并解析响应
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                return com.alibaba.fastjson.JSON.parseObject(responseBody, ToolsCallAIResult.class);
            }
        } catch (Exception e) {
            log.error("调用 Azure GPT 接口失败", e);
            throw new RuntimeException("调用 Azure GPT 接口失败：" + e.getMessage(), e);
        }
    }

    /**
     * 构建入参
     *
     * @param systemPrompt
     * @param userContentList
     * @return
     */
    public ToolsCallAiRequest buildGptRequest(String systemPrompt, List<String> userContentList) {
        //构建入参
        ToolsCallAiRequest request = new ToolsCallAiRequest();

        //构建messages
        buildMessagesRequest(request, systemPrompt, userContentList);

        //构建MaxTokens
        request.setMax_tokens(maxTokens);

        return request;
    }

    /**
     * 构建messages
     */
    public void buildMessagesRequest(ToolsCallAiRequest request, String systemPrompt, List<String> userContentList) {
        List<ToolsCallMessageRequest> messages = new ArrayList<>();

        //构建系统消息
        if (!StringUtils.isEmpty(systemPrompt)) {
            ToolsCallMessageRequest systemMessage = new ToolsCallMessageRequest();
            systemMessage.setRole("system");
            systemMessage.setContent(systemPrompt);
            messages.add(systemMessage);
        }

        //构建用户消息
//        if (!CollectionUtils.isEmpty(userContentList)) {
//            for (String userContent : userContentList) {
//                ToolsCallMessageRequest userMessage = new ToolsCallMessageRequest();
//                userMessage.setRole("user");
//                userMessage.setContent(userContent);
//                messages.add(userMessage);
//            }
//        }

        request.setMessages(messages);
    }

    public static String getCorrect(String text) {
        AzureGptUtils gptUtils = new AzureGptUtils();

        ToolsCallAiRequest azureRequest = gptUtils.buildGptRequest(gptTemplate, new ArrayList<>(Arrays.asList(text)));

        ToolsCallAIResult result = gptUtils.sendGptRequest(chatGptUrl + method, gptKey, azureRequest);
        return result.getChoices().get(0).getMessage().getContent();
    }

    public static void main(String[] args) {

        AzureGptUtils gptUtils = new AzureGptUtils();

        String text = "星期六9月8日晴今天是自从开学以来的第一个双休日,我们可都是非常期待这一个假期的,在学校里呆了整整一个星期,终于回家了,好开心啊!而且这次的作业也挺少的。今天早上虽说不用早起去上学,但我也还是很早就起来了,可能是因为前几天在学校时总是起的很早的缘故吧,已经习惯每天早起了。今天早上我起来后,洗漱完我就去写作业了,当我刚刚写完英语作业的时候,妈妈对我说: “你带你小妹妹去你奶奶家玩儿会去,让我自己在家清静一会儿,最好等你们吃完午饭再回来。” 我说: “那万一她刚到奶奶家就吵着要回来那该怎么办啊?” 妈妈却说: “那就是你的事了,你自己看着办,别问我。” 然后我只好认命的带她去奶奶家了,果然,在奶奶家还没呆了有十分钟呢,她就要嚷嚷着要回家。我哄了她大半天才哄住她,可又没过几分钟她又对我说: “姐姐,我要吃饼干。” 这可又把我给难坏了,无论我怎么哄她都不行,还我想想去森森草草的啊! 布满该怎么哭开了,烦死我了快。还好过了一会儿爸爸就办了,照顾妹妹好辛苦啊!";

        ToolsCallAiRequest azureRequest = gptUtils.buildGptRequest(gptTemplate, new ArrayList<>(Collections.singletonList(text)));

        ToolsCallAIResult result = gptUtils.sendGptRequest(chatGptUrl +  method, gptKey, azureRequest);
        String gptResult = result.getChoices().get(0).getMessage().getContent();
        log.info("gptResult:{}", gptResult);
    }
}
