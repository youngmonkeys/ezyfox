package com.tvd12.ezyfox.codec.testing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.codec.JacksonSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.test.assertion.Asserts;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;

public class JacksonSimpleDeserializerDosPerformanceTest {

    private final JacksonSimpleDeserializer deserializer =
        new JacksonSimpleDeserializer(new ObjectMapper());

    private static final int ONE_MB = 1024 * 1024;

    @Test
    public void oneMegabyteDeepArraysAreRejectedTest() {
        // given
        byte[] bytes = (repeat("[", ONE_MB / 2) + repeat("]", ONE_MB / 2))
            .getBytes(StandardCharsets.UTF_8);

        // when
        long startTime = System.currentTimeMillis();
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(bytes));
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Asserts.assertEqualsType(e, EzyCodecException.class);
        Assert.assertTrue(elapsedTime < 1000, "took: " + elapsedTime + " ms");
    }

    @Test
    public void oneMegabyteDeepObjectsAreRejectedTest() {
        // given
        int depth = ONE_MB / 6;
        byte[] bytes = (repeat("{\"a\":", depth) + "1" + repeat("}", depth))
            .getBytes(StandardCharsets.UTF_8);

        // when
        long startTime = System.currentTimeMillis();
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(bytes));
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Asserts.assertEqualsType(e, EzyCodecException.class);
        Assert.assertTrue(elapsedTime < 1000, "took: " + elapsedTime + " ms");
    }

    @Test
    public void manyMaxDepthBranchesTest() {
        // given
        String branch = repeat("[", 999) + repeat("]", 999) + ",";
        byte[] bytes = ("[" + repeat(branch, 500) + "1]")
            .getBytes(StandardCharsets.UTF_8);

        // when
        long startTime = System.currentTimeMillis();
        EzyArray array = deserializer.deserialize(bytes);
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Asserts.assertEquals(array.size(), 501);
        Assert.assertTrue(elapsedTime < 3000, "took: " + elapsedTime + " ms");
    }

    @Test
    public void maxWebsocketFrameDeepArraysTest() {
        // given
        int depth = 999;
        byte[] bytes = (repeat("[", depth) + "1" + repeat("]", depth))
            .getBytes(StandardCharsets.UTF_8);

        // when
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 1000; ++i) {
            Asserts.assertNotNull(deserializer.deserialize(bytes));
        }
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Assert.assertTrue(elapsedTime < 2000, "1000 frames took: " + elapsedTime + " ms");
    }

    private static String repeat(String value, int times) {
        StringBuilder builder = new StringBuilder(value.length() * times);
        for (int i = 0; i < times; ++i) {
            builder.append(value);
        }
        return builder.toString();
    }
}
