package com.tvd12.ezyfox.codec.testing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.codec.EzyMessageDeserializer;
import com.tvd12.ezyfox.codec.JacksonSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.test.assertion.Asserts;
import com.tvd12.test.base.BaseTest;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class JacksonSimpleDeserializerTest extends BaseTest {

    private final ObjectMapper objectMapper
        = new ObjectMapper();
    private final EzyMessageDeserializer deserializer
        = new JacksonSimpleDeserializer(objectMapper);

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test() {
        EzyArray a1 = deserializer.deserialize(ByteBuffer.wrap(new byte[]{1, 2, 3}));
        System.out.print("a1: " + a1);
    }

    @Test
    public void test2() {
        EzyArray a1 = deserializer.deserialize("[1, 2, 3]");
        System.out.println(a1);
        String json = "[\"1\", \"2.3\", \"" + UUID.randomUUID() + "\"]";
        EzyArray a2 = deserializer.deserialize(json);
        System.out.println("a2: " + a2);
        assert a2.get(0, BigInteger.class).equals(new BigInteger("1"));
        assert a2.get(1, BigDecimal.class).equals(new BigDecimal("2.3"));
        System.out.println(a2.get(2, UUID.class));
    }

    @Test(expectedExceptions = IllegalArgumentException.class)
    public void test3() {
        EzyArray a1 = deserializer.deserialize("1, 2, 3");
        System.out.println(a1);
    }

    @Test
    public void deserializeOnlyRemainingBytes() {
        // given
        ByteBuffer buffer = ByteBuffer.wrap("x[1,2]".getBytes(StandardCharsets.UTF_8));
        buffer.get();

        // when
        EzyArray actual = deserializer.deserialize(buffer);

        // then
        Asserts.assertEquals(actual.size(), 2);
        Asserts.assertEquals(actual.get(0, Integer.class), 1);
        Asserts.assertEquals(actual.get(1, Integer.class), 2);
        Asserts.assertEquals(buffer.remaining(), 0);
    }

    @Test
    public void parseArrayTest() throws Exception {
        ExJacksonSimpleDeserializer exDeserializer =
            new ExJacksonSimpleDeserializer(objectMapper);

        EzyArray actual = exDeserializer.parseArray(
            objectMapper.readTree("[1, [2], {\"a\": 3}]")
        );

        Asserts.assertEquals(actual.size(), 3);
        Asserts.assertEquals(actual.get(0, Integer.class), 1);
        Asserts.assertEquals(actual.get(1, EzyArray.class).get(0, Integer.class), 2);
        Asserts.assertEquals(actual.get(2, EzyObject.class).get("a", Integer.class), 3);
    }

    @Test
    public void parseObjectTest() throws Exception {
        ExJacksonSimpleDeserializer exDeserializer =
            new ExJacksonSimpleDeserializer(objectMapper);

        EzyObject actual = exDeserializer.parseObject(
            objectMapper.readTree("{\"a\": 1, \"b\": [2], \"c\": {\"d\": \"e\"}}")
        );

        Asserts.assertEquals(actual.size(), 3);
        Asserts.assertEquals(actual.get("a", Integer.class), 1);
        Asserts.assertEquals(actual.get("b", EzyArray.class).get(0, Integer.class), 2);
        Asserts.assertEquals(actual.get("c", EzyObject.class).get("d", String.class), "e");
    }

    @Test
    public void deserializeScalarTest() {
        Asserts.assertEquals(deserializer.deserialize("1"), 1);
        Asserts.assertEquals(deserializer.deserialize("2.5"), 2.5D);
        Asserts.assertEquals(deserializer.deserialize("true"), Boolean.TRUE);
        Asserts.assertEquals(deserializer.deserialize("\"abc\""), "abc");
        Asserts.assertNull(deserializer.deserialize("null"));
    }

    @Test
    public void positiveMaxDepthTest() {
        ExJacksonSimpleDeserializer exDeserializer =
            new ExJacksonSimpleDeserializer(objectMapper, 3);

        Asserts.assertEquals(exDeserializer.getMaxDepth(), 3);
    }

    @Test
    public void nonPositiveMaxDepthUsesDefaultTest() {
        ExJacksonSimpleDeserializer zeroDeserializer =
            new ExJacksonSimpleDeserializer(objectMapper, 0);
        ExJacksonSimpleDeserializer negativeDeserializer =
            new ExJacksonSimpleDeserializer(objectMapper, -1);

        Asserts.assertEquals(
            zeroDeserializer.getMaxDepth(),
            JacksonSimpleDeserializer.DEFAULT_MAX_DEPTH
        );
        Asserts.assertEquals(
            negativeDeserializer.getMaxDepth(),
            JacksonSimpleDeserializer.DEFAULT_MAX_DEPTH
        );
    }

    private static class ExJacksonSimpleDeserializer extends JacksonSimpleDeserializer {

        ExJacksonSimpleDeserializer(ObjectMapper objectMapper) {
            super(objectMapper);
        }

        ExJacksonSimpleDeserializer(ObjectMapper objectMapper, int maxDepth) {
            super(objectMapper, maxDepth);
        }

        int getMaxDepth() {
            return maxDepth;
        }

        @Override
        public EzyArray parseArray(JsonNode node) {
            return super.parseArray(node);
        }

        @Override
        public EzyObject parseObject(JsonNode node) {
            return super.parseObject(node);
        }
    }
}
