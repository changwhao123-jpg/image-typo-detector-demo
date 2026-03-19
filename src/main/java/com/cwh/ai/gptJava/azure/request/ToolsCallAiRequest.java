package com.cwh.ai.gptJava.azure.request;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  17:02
 * @Description:
 */
@Data
public class ToolsCallAiRequest implements Serializable {
    private static final long serialVersionUID = 1479588046185858471L;

    /**
     * 信息内容
     */
    private List<ToolsCallMessageRequest> messages;

    /**
     * 返回值最大token数
     */
    private Integer max_tokens;

    /**
     * 工具
     */
    private List<ToolsCallFunctionRequest> tools;
}
