package com.cwh.ai.gptJava.azure.response;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  16:50
 * @Description:
 */
@Data
public class ToolsCallDetailDto implements Serializable {
    private static final long serialVersionUID = -6280732235364235301L;

    private String id;

    private String type;

    private ToolsCallFunctionDto function;
}
