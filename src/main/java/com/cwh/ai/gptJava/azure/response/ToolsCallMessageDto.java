package com.cwh.ai.gptJava.azure.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  09:45
 * @Description:
 */
@Data
public class ToolsCallMessageDto implements Serializable {
    private static final long serialVersionUID = -2223859703895587006L;

    /**
     * 文字内容
     */
    private String content;

    /**
     * 角色
     */
    private String role;

    /**
     * 方法
     */
    private List<ToolsCallDetailDto> tool_calls;
}
