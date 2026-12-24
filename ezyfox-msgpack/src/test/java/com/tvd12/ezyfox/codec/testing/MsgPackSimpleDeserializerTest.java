package com.tvd12.ezyfox.codec.testing;

import com.tvd12.ezyfox.builder.EzyObjectBuilder;
import com.tvd12.ezyfox.codec.MsgPackSimpleDeserializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.ezyfox.io.EzyInts;
import com.tvd12.ezyfox.io.EzyLongs;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.io.IOException;
import java.util.Arrays;

public class MsgPackSimpleDeserializerTest extends MsgPackCodecTest {

    @Test
    public void unsupportedTypeTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[] neverUsed = new byte[]{(byte) 0xc1};
        byte[] fixExt1 = new byte[]{(byte) 0xd4, 1, 1};

        // when
        Throwable e1 = Asserts.assertThrows(() -> deserializer.deserialize(neverUsed));
        Throwable e2 = Asserts.assertThrows(() -> deserializer.deserialize(fixExt1));

        // then
        Asserts.assertEqualsType(e1, EzyCodecException.class);
        Asserts.assertEqualsType(e2, EzyCodecException.class);
    }

    @Test
    public void deepNestedArrayTest() {
        // given
        int depth = 100_000;
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer(depth + 1);
        byte[] bytes = new byte[depth + 1];
        Arrays.fill(bytes, (byte) 0x91);
        bytes[depth] = (byte) 0x90;

        // when
        EzyArray actual = deserializer.deserialize(bytes);

        // then
        EzyArray current = actual;
        for (int i = 0; i < depth; ++i) {
            Asserts.assertEquals(current.size(), 1);
            current = current.get(0);
        }
        Asserts.assertEquals(current.size(), 0);
    }

    @Test
    public void deepNestedMapTest() {
        // given
        int depth = 50_000;
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer(depth + 1);
        byte[] bytes = new byte[depth * 2 + 1];
        for (int i = 0; i < depth; ++i) {
            bytes[i * 2] = (byte) 0x81;
            bytes[i * 2 + 1] = 1;
        }
        bytes[depth * 2] = (byte) 0x80;

        // when
        EzyObject actual = deserializer.deserialize(bytes);

        // then
        EzyObject current = actual;
        for (int i = 0; i < depth; ++i) {
            Asserts.assertEquals(current.size(), 1);
            current = current.get(1);
        }
        Asserts.assertEquals(current.size(), 0);
    }

    @Test
    public void truncatedNestedDataTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[] bytes = new byte[100_000];
        Arrays.fill(bytes, (byte) 0x91);

        // when
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(bytes));

        // then
        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void unexpectedEndOfDataTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[][] inputs = new byte[][]{
            new byte[0],
            new byte[]{(byte) 0x91},
            new byte[]{(byte) 0x92, 1},
            new byte[]{(byte) 0x81, 1},
            new byte[]{(byte) 0x91, (byte) 0x81, 1}
        };

        for (byte[] input : inputs) {
            // when
            Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(input));

            // then
            Asserts.assertEqualsType(e, EzyCodecException.class);
            Asserts.assertEquals(e.getMessage(), "unexpected end of data");
        }
    }

    @Test
    public void mixedNestedTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        byte[] bytes = new byte[]{
            (byte) 0x92,
            (byte) 0x82, 1, (byte) 0x91, 2, 3, (byte) 0x80,
            (byte) 0xa1, 'x'
        };

        // when
        EzyArray actual = deserializer.deserialize(bytes);

        // then
        Asserts.assertEquals(actual.size(), 2);
        EzyObject first = actual.get(0);
        Asserts.assertEquals(((EzyArray) first.get(1)).size(), 1);
        Asserts.assertEquals(((EzyObject) first.get(3)).size(), 0);
        Asserts.assertEquals(actual.get(1, String.class), "x");
    }

    @Test
    public void test1() throws IOException {
        EzyObjectBuilder dataBuilder = newObjectBuilder()
            .append("a", 1)
            .append("b", 2)
            .append("c", (Integer) null)
            .append("d", false)
            .append("e", true)
            .append("f", new byte[]{'a', 'b', 'c'})
            .append("g", 1) // fix uint
            .append("h", -10)
            .append("i", EzyInts.bin2int(6))
            .append("j", EzyInts.bin2int(12))
            .append("k", EzyInts.bin2int(18))
            .append("l", EzyLongs.bin2long(34))
            .append("m", -EzyInts.bin2int(6))
            .append("n", -EzyInts.bin2int(12))
            .append("o", -EzyInts.bin2int(18))
            .append("p", -EzyLongs.bin2long(34));
        EzyArray request = newArrayBuilder()
            .append(15)
            .append(26)
            .append("abcdef")
            .append(dataBuilder)
            .build();
        byte[] bytes = msgPack.write(request);
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        EzyArray answer = deserializer.deserialize(bytes);
        getLogger().info("answer = {}", answer);
        int appId = answer.get(0);
        int command = answer.get(1);
        String token = answer.get(2);
        assert appId == 15 : "deserialize error";
        assert command == 26 : "deserialize error";
        assert token.equals("abcdef") : "deserialize error";
        Asserts.assertEquals(token, "abcdef");
    }

    @Test
    public void deserializeArrayDepthLimitTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer(3);
        byte[] allowed = new byte[]{(byte) 0x91, (byte) 0x91, (byte) 0x91, 1};
        byte[] exceeded = new byte[]{(byte) 0x91, (byte) 0x91, (byte) 0x91, (byte) 0x91, 1};
        byte[] exceededEmpty = new byte[]{(byte) 0x91, (byte) 0x91, (byte) 0x91, (byte) 0x90};

        // when
        EzyArray array = deserializer.deserialize(allowed);
        Throwable e1 = Asserts.assertThrows(() -> deserializer.deserialize(exceeded));
        Throwable e2 = Asserts.assertThrows(() -> deserializer.deserialize(exceededEmpty));

        // then
        Asserts.assertEquals(
            array.get(0, EzyArray.class).get(0, EzyArray.class).get(0, int.class),
            1
        );
        Asserts.assertEqualsType(e1, EzyCodecException.class);
        Asserts.assertEquals(e1.getMessage(), "nesting depth exceeds the limit: 3");
        Asserts.assertEqualsType(e2, EzyCodecException.class);
    }

    @Test
    public void deserializeMapDepthLimitTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer(2);
        byte[] allowed = new byte[]{(byte) 0x81, (byte) 0xa1, 'a', (byte) 0x81, (byte) 0xa1, 'b', 1};
        byte[] exceeded = new byte[]{
            (byte) 0x81, (byte) 0xa1, 'a',
            (byte) 0x81, (byte) 0xa1, 'b',
            (byte) 0x91, 1
        };

        // when
        EzyObject object = deserializer.deserialize(allowed);
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(exceeded));

        // then
        Asserts.assertEquals(
            object.get("a", EzyObject.class).get("b", int.class),
            1
        );
        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void deserializeDeepArrayWithDefaultLimitTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        int depth = MsgPackSimpleDeserializer.DEFAULT_MAX_DEPTH + 1;
        byte[] bytes = new byte[depth + 1];
        Arrays.fill(bytes, 0, depth, (byte) 0x91);
        bytes[depth] = 1;

        // when
        Throwable e = Asserts.assertThrows(() -> deserializer.deserialize(bytes));

        // then
        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void invalidMaxDepthUsesDefaultTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer(0);
        int depth = MsgPackSimpleDeserializer.DEFAULT_MAX_DEPTH;
        byte[] bytes = new byte[depth + 1];
        Arrays.fill(bytes, 0, depth, (byte) 0x91);
        bytes[depth] = 1;

        // when
        EzyArray array = deserializer.deserialize(bytes);

        // then
        Asserts.assertEquals(array.size(), 1);
    }
}
