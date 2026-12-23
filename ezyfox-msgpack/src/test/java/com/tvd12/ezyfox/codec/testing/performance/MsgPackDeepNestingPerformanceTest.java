package com.tvd12.ezyfox.codec.testing.performance;

import com.tvd12.ezyfox.codec.EzyByteToObjectDecoder;
import com.tvd12.ezyfox.codec.EzyMessage;
import com.tvd12.ezyfox.codec.EzyObjectToByteEncoder;
import com.tvd12.ezyfox.codec.MsgPackCodecCreator;
import com.tvd12.ezyfox.codec.MsgPackSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.exception.EzyArrayGetException;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.test.assertion.Asserts;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

public class MsgPackDeepNestingPerformanceTest {

    private static final int SERVER_MAX_REQUEST_SIZE = 4096;
    private static final int ONE_MB = 1024 * 1024;
    private static final long MAX_MILLIS = 1000;

    @Test
    public void oneMegabyteDeepArraysAreRejectedTest() {
        assertRejectedQuickly(newDeepArrays(ONE_MB));
    }

    @Test
    public void deepMapsAreRejectedTest() {
        assertRejectedQuickly(newDeepMaps(ONE_MB));
    }

    @Test
    public void manyMaxRequestSizeDeepPacketsAreRejectedTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[] arrays = newDeepArrays(SERVER_MAX_REQUEST_SIZE);
        byte[] maps = newDeepMaps(SERVER_MAX_REQUEST_SIZE);

        // when
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 1000; ++i) {
            Asserts.assertEqualsType(
                Asserts.assertThrows(() -> deserializer.deserialize(arrays)),
                EzyCodecException.class
            );
            Asserts.assertEqualsType(
                Asserts.assertThrows(() -> deserializer.deserialize(maps)),
                EzyCodecException.class
            );
        }
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Assert.assertTrue(
            elapsedTime < MAX_MILLIS,
            "2000 deep packets took: " + elapsedTime + " ms"
        );
    }

    @Test
    public void compressedDeepPacketsThroughCodecAreRejectedTest() throws Exception {
        // given
        MsgPackCodecCreator codecCreator = new MsgPackCodecCreator(false);
        EzyObjectToByteEncoder encoder = codecCreator.newEncoder();
        EzyByteToObjectDecoder decoder = codecCreator.newDecoder(SERVER_MAX_REQUEST_SIZE);
        byte[] withinSize = newFrame(encoder, newDeepArrays(SERVER_MAX_REQUEST_SIZE));
        byte[] overSize = newFrame(encoder, newDeepArrays(ONE_MB));
        Asserts.assertTrue(withinSize.length < SERVER_MAX_REQUEST_SIZE);
        Asserts.assertTrue(overSize.length < SERVER_MAX_REQUEST_SIZE);

        // when
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 500; ++i) {
            Asserts.assertNotNull(Asserts.assertThrows(() -> decode(decoder, withinSize)));
            Asserts.assertNotNull(Asserts.assertThrows(() -> decode(decoder, overSize)));
        }
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Assert.assertTrue(
            elapsedTime < MAX_MILLIS * 2,
            "1000 compressed deep packets took: " + elapsedTime + " ms"
        );
    }

    @Test
    public void getWrongTypeFromMaxDepthDataTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[] bytes = newDeepArrays(MsgPackSimpleDeserializer.DEFAULT_MAX_DEPTH + 1);

        // when
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < 1000; ++i) {
            EzyArray array = deserializer.deserialize(bytes);
            Throwable e = Asserts.assertThrows(() -> array.get(0, int.class));
            Asserts.assertEqualsType(e, EzyArrayGetException.class);
        }
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Assert.assertTrue(
            elapsedTime < MAX_MILLIS,
            "1000 max depth packets took: " + elapsedTime + " ms"
        );
    }

    private static void assertRejectedQuickly(byte[] bytes) {
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        long startTime = System.currentTimeMillis();
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(bytes));
        long elapsedTime = System.currentTimeMillis() - startTime;
        Asserts.assertEqualsType(e, EzyCodecException.class);
        Assert.assertTrue(elapsedTime < MAX_MILLIS, "took: " + elapsedTime + " ms");
    }

    private static byte[] newDeepArrays(int size) {
        byte[] bytes = new byte[size];
        Arrays.fill(bytes, (byte) 0x91);
        bytes[size - 1] = 1;
        return bytes;
    }

    private static byte[] newDeepMaps(int size) {
        int depth = (size - 1) / 3;
        byte[] bytes = new byte[depth * 3 + 1];
        for (int i = 0; i < depth; ++i) {
            bytes[i * 3] = (byte) 0x81;
            bytes[i * 3 + 1] = (byte) 0xa1;
            bytes[i * 3 + 2] = 'a';
        }
        bytes[depth * 3] = 1;
        return bytes;
    }

    private static byte[] newFrame(
        EzyObjectToByteEncoder encoder,
        byte[] content
    ) throws Exception {
        byte[] compressed = encoder.compressMessageContent(content);
        return encoder.encryptMessageContent(compressed, null, true);
    }

    private static Object decode(
        EzyByteToObjectDecoder decoder,
        byte[] bytes
    ) throws Exception {
        Queue<EzyMessage> queue = new LinkedList<>();
        decoder.decode(ByteBuffer.wrap(bytes), queue);
        return decoder.decode(queue.poll());
    }
}
