package com.cwh.ai.gptJava.azure.request;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  17:10
 * @Description:
 */
@Data
public class ToolsCallFunctionDetailRequest implements Serializable {
    private static final long serialVersionUID = -4464431998835176796L;

    private String name;

    private String description;

    private ToolsCallParametersRequest parameters;
}
