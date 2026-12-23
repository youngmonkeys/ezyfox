package com.tvd12.ezyfox.binding.exception;

import lombok.Getter;

@Getter
public class EzyUnmarshalDepthException extends IllegalArgumentException {
    private static final long serialVersionUID = -2954180562318376447L;

    protected final int maxDepth;

    public EzyUnmarshalDepthException(int maxDepth) {
        super("unmarshal depth exceeds the limit: " + maxDepth);
        this.maxDepth = maxDepth;
    }
}
