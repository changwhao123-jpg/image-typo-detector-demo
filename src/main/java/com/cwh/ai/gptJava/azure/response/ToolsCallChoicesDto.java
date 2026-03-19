package com.cwh.ai.gptJava.azure.response;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  18:27
 * @Description:
 */
@Data
public class ToolsCallChoicesDto implements Serializable {
    private static final long serialVersionUID = 7218978464741069338L;

    private ToolsCallMessageDto message;
}
