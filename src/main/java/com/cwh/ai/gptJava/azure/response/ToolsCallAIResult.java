package com.cwh.ai.gptJava.azure.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/8  17:55
 * @Description:
 */
@Data
public class ToolsCallAIResult implements Serializable {
    private static final long serialVersionUID = 5917335838934021735L;

    private List<ToolsCallChoicesDto> choices;
}
