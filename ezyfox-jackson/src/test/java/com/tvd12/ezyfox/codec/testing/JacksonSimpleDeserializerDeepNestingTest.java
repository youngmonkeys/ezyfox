package com.tvd12.ezyfox.codec.testing;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonFactoryBuilder;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.codec.JacksonSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.test.assertion.Asserts;
import org.testng.Assert;
import org.testng.annotations.Test;

public class JacksonSimpleDeserializerDeepNestingTest {

    private final JacksonSimpleDeserializer deserializer =
        new JacksonSimpleDeserializer(newUnlimitedDepthObjectMapper(), Integer.MAX_VALUE);

    private static final int DEEP = 100_000;

    @Test
    public void deepArraysTest() {
        // given
        String json = repeat("[", DEEP) + "1" + repeat("]", DEEP);

        // when
        Object current = deserializer.deserialize(json);

        // then
        for (int i = 0; i < DEEP; ++i) {
            Asserts.assertTrue(current instanceof EzyArray);
            EzyArray array = (EzyArray) current;
            Asserts.assertEquals(array.size(), 1);
            current = array.get(0);
        }
        Asserts.assertEquals(current, 1);
    }

    @Test
    public void deepObjectsTest() {
        // given
        String json = repeat("{\"a\":", DEEP) + "1" + repeat("}", DEEP);

        // when
        Object current = deserializer.deserialize(json);

        // then
        for (int i = 0; i < DEEP; ++i) {
            Asserts.assertTrue(current instanceof EzyObject);
            EzyObject object = (EzyObject) current;
            Asserts.assertEquals(object.size(), 1);
            current = object.get("a");
        }
        Asserts.assertEquals(current, 1);
    }

    @Test
    public void deepMixedValuesTest() {
        // given
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < DEEP; ++i) {
            builder.append('[').append(i).append(",null,true,{\"v\":");
        }
        builder.append("\"leaf\"").append(repeat("}]", DEEP));

        // when
        Object current = deserializer.deserialize(builder.toString());

        // then
        for (int i = 0; i < DEEP; ++i) {
            Asserts.assertTrue(current instanceof EzyArray);
            EzyArray array = (EzyArray) current;
            Asserts.assertEquals(array.size(), 4);
            Asserts.assertEquals(array.get(0), i);
            Asserts.assertNull(array.get(1));
            Asserts.assertEquals(array.get(2), Boolean.TRUE);
            EzyObject object = array.get(3);
            Asserts.assertEquals(object.size(), 1);
            current = object.get("v");
        }
        Asserts.assertEquals(current, "leaf");
    }

    @Test
    public void deepValueWithSiblingsTest() {
        // given
        String json = "{\"first\":" + repeat("[", DEEP) + repeat("]", DEEP)
            + ",\"second\":\"x\",\"third\":[1,{\"k\":2}]}";

        // when
        EzyObject object = deserializer.deserialize(json);

        // then
        Asserts.assertEquals(object.size(), 3);
        Asserts.assertEquals(object.get("second"), "x");
        EzyArray third = object.get("third");
        Asserts.assertEquals(third.size(), 2);
        Asserts.assertEquals(third.get(0), 1);
        Asserts.assertEquals(((EzyObject) third.get(1)).get("k"), 2);
        Object current = object.get("first");
        for (int i = 0; i < DEEP - 1; ++i) {
            current = ((EzyArray) current).get(0);
        }
        Asserts.assertEquals(((EzyArray) current).size(), 0);
    }

    @Test
    public void emptyContainersTest() {
        // given
        String json = "[[],{},[{}],{\"a\":[]}]";

        // when
        EzyArray array = deserializer.deserialize(json);

        // then
        Asserts.assertEquals(array.size(), 4);
        Asserts.assertEquals(((EzyArray) array.get(0)).size(), 0);
        Asserts.assertEquals(((EzyObject) array.get(1)).size(), 0);
        Asserts.assertEquals(((EzyObject) ((EzyArray) array.get(2)).get(0)).size(), 0);
        Asserts.assertEquals(((EzyArray) ((EzyObject) array.get(3)).get("a")).size(), 0);
    }

    @Test
    public void defaultMaxDepthWithUnlimitedObjectMapperTest() {
        // given
        JacksonSimpleDeserializer limitedDeserializer =
            new JacksonSimpleDeserializer(newUnlimitedDepthObjectMapper());
        int maxDepth = JacksonSimpleDeserializer.DEFAULT_MAX_DEPTH;
        String accepted = repeat("[", maxDepth) + repeat("]", maxDepth);
        String rejected = repeat("{\"a\":", maxDepth + 1) + "1" + repeat("}", maxDepth + 1);

        // when
        EzyArray array = limitedDeserializer.deserialize(accepted);
        Throwable e = Asserts.assertThrows(() -> limitedDeserializer.deserialize(rejected));

        // then
        Asserts.assertEquals(array.size(), 1);
        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void customMaxDepthTest() {
        // given
        JacksonSimpleDeserializer limitedDeserializer =
            new JacksonSimpleDeserializer(newUnlimitedDepthObjectMapper(), 3);

        // when
        EzyArray accepted = limitedDeserializer.deserialize("[[[1]],{\"a\":[2]}]");
        Throwable e = Asserts.assertThrows(() -> limitedDeserializer.deserialize("[[[[1]]]]"));

        // then
        Asserts.assertEquals(accepted.size(), 2);
        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void oneMegabyteDeepPayloadWithUnlimitedObjectMapperIsRejectedQuicklyTest() {
        // given
        JacksonSimpleDeserializer limitedDeserializer =
            new JacksonSimpleDeserializer(newUnlimitedDepthObjectMapper());
        int depth = 1024 * 1024 / 5;
        String json = repeat("{\"a\":", depth) + "1" + repeat("}", depth);

        // when
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 4; ++i) {
            Throwable e = Asserts.assertThrows(() -> limitedDeserializer.deserialize(json));
            Asserts.assertEqualsType(e, EzyCodecException.class);
        }
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Assert.assertTrue(elapsedTime < 2000, "4 payloads took: " + elapsedTime + " ms");
    }

    private static ObjectMapper newUnlimitedDepthObjectMapper() {
        JsonFactory factory = new JsonFactoryBuilder()
            .streamReadConstraints(
                StreamReadConstraints.builder()
                    .maxNestingDepth(Integer.MAX_VALUE)
                    .build()
            )
            .build();
        return new ObjectMapper(factory);
    }

    private static String repeat(String value, int times) {
        StringBuilder builder = new StringBuilder(value.length() * times);
        for (int i = 0; i < times; ++i) {
            builder.append(value);
        }
        return builder.toString();
    }
}
