package com.tvd12.ezyfox.codec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.ezyfox.io.EzyByteBuffers;

import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.Map.Entry;

public class JacksonSimpleDeserializer implements EzyMessageDeserializer {

    protected final ObjectMapper objectMapper;
    protected final int maxDepth;

    public static final int DEFAULT_MAX_DEPTH = 1000;

    public JacksonSimpleDeserializer(ObjectMapper objectMapper) {
        this(objectMapper, DEFAULT_MAX_DEPTH);
    }

    public JacksonSimpleDeserializer(ObjectMapper objectMapper, int maxDepth) {
        this.objectMapper = objectMapper;
        this.maxDepth = maxDepth > 0 ? maxDepth : DEFAULT_MAX_DEPTH;
    }

    @Override
    public <T> T deserialize(ByteBuffer buffer) {
        return deserialize(EzyByteBuffers.getRemainingBytes(buffer));
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T deserialize(byte[] data) {
        return (T) parse(readTree(data));
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T deserialize(String text) {
        return (T) parse(readTree(text));
    }

    protected JsonNode readTree(byte[] data) {
        try {
            return objectMapper.readTree(data);
        } catch (Exception e) {
            throw new EzyCodecException("read tree error", e);
        }
    }

    protected JsonNode readTree(String text) {
        try {
            return objectMapper.readTree(text);
        } catch (Exception e) {
            throw new EzyCodecException("read tree error", e);
        }
    }

    protected Object parse(JsonNode node) {
        if (node.isArray() || node.isObject()) {
            return parseContainer(node);
        }
        return parseValue(node);
    }

    private Object parseValue(JsonNode node) {
        if (node.isBoolean()) {
            return parseBoolean(node);
        }
        if (node.isNumber()) {
            return parseNumber(node);
        }
        if (node.isNull()) {
            return null;
        }
        return parseText(node);
    }

    protected String parseText(JsonNode node) {
        return node.asText();
    }

    protected Number parseNumber(JsonNode node) {
        return node.numberValue();
    }

    protected boolean parseBoolean(JsonNode node) {
        return node.asBoolean();
    }

    protected EzyArray parseArray(JsonNode node) {
        return (EzyArray) parseContainer(node);
    }

    protected EzyObject parseObject(JsonNode node) {
        return (EzyObject) parseContainer(node);
    }

    private Object parseContainer(JsonNode root) {
        ParseFrame frame = newFrame(null, null, root);
        while (true) {
            String key = null;
            JsonNode child = null;
            if (frame.array != null) {
                if (frame.elements.hasNext()) {
                    child = frame.elements.next();
                }
            } else if (frame.fields.hasNext()) {
                Entry<String, JsonNode> field = frame.fields.next();
                key = field.getKey();
                child = field.getValue();
            }
            if (child == null) {
                Object value = frame.value();
                if (frame.parent == null) {
                    return value;
                }
                frame.parent.add(frame.key, value);
                frame = frame.parent;
            } else if (child.isArray() || child.isObject()) {
                frame = newFrame(frame, key, child);
            } else {
                frame.add(key, parseValue(child));
            }
        }
    }

    private ParseFrame newFrame(ParseFrame parent, String key, JsonNode node) {
        int depth = parent != null ? parent.depth + 1 : 1;
        if (depth > maxDepth) {
            throw new EzyCodecException(
                "nesting depth exceeds the limit: " + maxDepth
            );
        }
        return new ParseFrame(parent, key, node, depth);
    }

    private static final class ParseFrame {
        private final ParseFrame parent;
        private final String key;
        private final int depth;
        private final EzyArray array;
        private final EzyObject object;
        private final Iterator<JsonNode> elements;
        private final Iterator<Entry<String, JsonNode>> fields;

        private ParseFrame(ParseFrame parent, String key, JsonNode node, int depth) {
            this.parent = parent;
            this.key = key;
            this.depth = depth;
            if (node.isArray()) {
                this.array = EzyEntityFactory.newArray();
                this.object = null;
                this.elements = node.elements();
                this.fields = null;
            } else {
                this.array = null;
                this.object = EzyEntityFactory.newObject();
                this.elements = null;
                this.fields = node.fields();
            }
        }

        private Object value() {
            return array != null ? array : object;
        }

        private void add(String key, Object value) {
            if (array != null) {
                array.add(value);
            } else {
                object.put(key, value);
            }
        }
    }
}
