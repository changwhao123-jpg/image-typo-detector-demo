package com.cwh.ai.gptJava.azure.request;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author:Gaomingze
 * @Date: 2024/7/9  17:12
 * @Description:
 */
@Data
public class ToolsCallParametersRequest<T> implements Serializable {
    private static final long serialVersionUID = -547365076691706695L;

    private String type;

    /**
     * 参数的对象
     */
    private T properties;
}
