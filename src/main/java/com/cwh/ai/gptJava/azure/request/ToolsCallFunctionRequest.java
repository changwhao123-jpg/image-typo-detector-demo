package com.cwh.ai.gptJava.azure.request;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  17:08
 * @Description:
 */
@Data
public class ToolsCallFunctionRequest implements Serializable {
    private static final long serialVersionUID = 4744911224774450475L;

    private String type;

    private ToolsCallFunctionDetailRequest function;


}
