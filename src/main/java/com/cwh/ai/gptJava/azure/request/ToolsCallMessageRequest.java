package com.cwh.ai.gptJava.azure.request;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  17:07
 * @Description:
 */
@Data
public class ToolsCallMessageRequest implements Serializable {
    private static final long serialVersionUID = -2720310731929601560L;

    /**
     * 角色
     */
    private String role;

    /**
     * 内容
     */
    private String content;
}
