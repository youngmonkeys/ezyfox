package com.tvd12.ezyfox.codec;

import com.tvd12.ezyfox.exception.EzyMaxRequestSizeException;

public class JacksonByteToMessageDecoder implements EzyStringToObjectDecoder {

    private final EzyMessageDeserializer deserializer;
    private final int maxSize;

    public JacksonByteToMessageDecoder(EzyMessageDeserializer deserializer) {
        this(deserializer, 0);
    }

    public JacksonByteToMessageDecoder(
        EzyMessageDeserializer deserializer,
        int maxSize
    ) {
        this.deserializer = deserializer;
        this.maxSize = maxSize;
    }

    @Override
    public Object decode(String bytes) {
        checkSize(bytes.length());
        return deserializer.deserialize(bytes);
    }

    @Override
    public Object decode(byte[] bytes) {
        checkSize(bytes.length);
        return deserializer.deserialize(bytes);
    }

    private void checkSize(int size) {
        if (maxSize > 0 && size > maxSize) {
            throw new EzyMaxRequestSizeException(size, maxSize);
        }
    }
}
