package com.tvd12.ezyfox.codec.testing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.codec.JacksonByteToMessageDecoder;
import com.tvd12.ezyfox.codec.JacksonCodecCreator;
import com.tvd12.ezyfox.codec.JacksonSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.exception.EzyMaxRequestSizeException;
import com.tvd12.ezyfox.util.EzyEntityArrays;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;

public class JacksonByteToMessageDecoderTest {

    @Test
    public void decodeArrayTest() {
        // given
        JacksonCodecCreator creator = new JacksonCodecCreator();
        JacksonByteToMessageDecoder decoder = (JacksonByteToMessageDecoder) creator.newDecoder(128);

        // when
        Object actual = decoder.decode("[1, 2, 3]");

        // then
        Asserts.assertEquals(
            actual,
            EzyEntityArrays.newArray(1, 2, 3)
        );
    }

    @Test
    public void decodeArrayByBytesTest() {
        // given
        JacksonCodecCreator creator = new JacksonCodecCreator();
        JacksonByteToMessageDecoder decoder = (JacksonByteToMessageDecoder) creator.newDecoder(128);

        // when
        Object actual = decoder.decode("[1, 2, 3]".getBytes(StandardCharsets.UTF_8));

        // then
        Asserts.assertEquals(
            actual,
            EzyEntityArrays.newArray(1, 2, 3)
        );
    }

    @Test
    public void decodeStringOverMaxSizeTest() {
        // given
        JacksonCodecCreator creator = new JacksonCodecCreator();
        JacksonByteToMessageDecoder decoder = (JacksonByteToMessageDecoder) creator.newDecoder(8);

        // when
        Throwable e = Asserts.assertThrows(() -> decoder.decode("[1, 2, 3, 4]"));

        // then
        Asserts.assertEqualsType(e, EzyMaxRequestSizeException.class);
    }

    @Test
    public void decodeBytesOverMaxSizeTest() {
        // given
        JacksonCodecCreator creator = new JacksonCodecCreator();
        JacksonByteToMessageDecoder decoder = (JacksonByteToMessageDecoder) creator.newDecoder(8);
        byte[] bytes = "[1, 2, 3, 4]".getBytes(StandardCharsets.UTF_8);

        // when
        Throwable e = Asserts.assertThrows(() -> decoder.decode(bytes));

        // then
        Asserts.assertEqualsType(e, EzyMaxRequestSizeException.class);
    }

    @Test
    public void decodeExactlyMaxSizeTest() {
        // given
        String text = "[1, 2, 3]";
        JacksonCodecCreator creator = new JacksonCodecCreator();
        JacksonByteToMessageDecoder decoder =
            (JacksonByteToMessageDecoder) creator.newDecoder(text.length());

        // when
        Object fromString = decoder.decode(text);
        Object fromBytes = decoder.decode(text.getBytes(StandardCharsets.UTF_8));

        // then
        Asserts.assertEquals(fromString, EzyEntityArrays.newArray(1, 2, 3));
        Asserts.assertEquals(fromBytes, EzyEntityArrays.newArray(1, 2, 3));
    }

    @Test
    public void decodeWithoutMaxSizeTest() {
        // given
        JacksonByteToMessageDecoder decoder = new JacksonByteToMessageDecoder(
            new JacksonSimpleDeserializer(new ObjectMapper())
        );
        StringBuilder builder = new StringBuilder("[0");
        for (int i = 1; i < 10_000; ++i) {
            builder.append(',').append(i);
        }
        String text = builder.append(']').toString();

        // when
        Object actual = decoder.decode(text);

        // then
        Asserts.assertEquals(((EzyArray) actual).size(), 10_000);
    }
}
