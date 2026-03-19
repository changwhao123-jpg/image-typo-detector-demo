package com.cwh.ai.gptJava.azure.response;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  16:51
 * @Description:
 */
@Data
public class ToolsCallFunctionDto implements Serializable {
    private static final long serialVersionUID = 4193054557020583564L;

    /**
     * 函数名称
     */
    private String name;

    /**
     * 生成的入参
     */
    private String arguments;
}
