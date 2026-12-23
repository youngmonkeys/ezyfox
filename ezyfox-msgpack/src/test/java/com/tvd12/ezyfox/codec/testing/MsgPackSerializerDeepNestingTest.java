package com.tvd12.ezyfox.codec.testing;

import com.tvd12.ezyfox.codec.EzyMessageSerializer;
import com.tvd12.ezyfox.codec.MsgPackSimpleDeserializer;
import com.tvd12.ezyfox.codec.MsgPackSimpleSerializer;
import com.tvd12.ezyfox.codec.MsgPackToByteBufferSerializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class MsgPackSerializerDeepNestingTest {

    private static final int DEEP = 100_000;
    private static final int DECODABLE_DEPTH = MsgPackSimpleDeserializer.DEFAULT_MAX_DEPTH;

    @Test
    public void deepEzyArraysTest() {
        // given
        Object value = newDeepEzyArrays(DEEP);
        byte[] expected = newDeepArrayBytes(DEEP);

        // when
        // then
        assertSerialized(value, expected);
    }

    @Test
    public void deepEzyObjectsTest() {
        // given
        Object value = newDeepEzyObjects(DEEP);
        byte[] expected = newDeepMapBytes(DEEP);

        // when
        // then
        assertSerialized(value, expected);
    }

    @Test
    public void deepListsTest() {
        // given
        Object value = 1;
        for (int i = 0; i < DEEP; ++i) {
            List<Object> list = new ArrayList<>();
            list.add(value);
            value = list;
        }
        byte[] expected = newDeepArrayBytes(DEEP);

        // when
        // then
        assertSerialized(value, expected);
    }

    @Test
    public void deepMapsTest() {
        // given
        Object value = 1;
        for (int i = 0; i < DEEP; ++i) {
            Map<Object, Object> map = new HashMap<>();
            map.put("a", value);
            value = map;
        }
        byte[] expected = newDeepMapBytes(DEEP);

        // when
        // then
        assertSerialized(value, expected);
    }

    @Test
    public void deepKeyIsWrittenBeforeItsValueTest() {
        // given
        Map<Object, Object> map = new IdentityHashMap<>();
        map.put(newDeepEzyArrays(DEEP), "v");
        byte[] expected = new byte[DEEP + 4];
        expected[0] = (byte) 0x81;
        Arrays.fill(expected, 1, DEEP + 1, (byte) 0x91);
        expected[DEEP + 1] = 1;
        expected[DEEP + 2] = (byte) 0xa1;
        expected[DEEP + 3] = 'v';

        // when
        // then
        assertSerialized(map, expected);
    }

    @Test
    public void mixedDeepValuesRoundTripTest() {
        // given
        MsgPackSimpleDeserializer deserializer = new MsgPackSimpleDeserializer();
        MsgPackSimpleSerializer simpleSerializer = new MsgPackSimpleSerializer();
        MsgPackToByteBufferSerializer bufferSerializer = new MsgPackToByteBufferSerializer();
        Object value = newMixedDeepValue((DECODABLE_DEPTH - 1) / 2);

        // when
        byte[] simpleBytes = simpleSerializer.serialize(value);
        byte[] bufferBytes = bufferSerializer.serialize(value);
        EzyArray decoded = deserializer.deserialize(simpleBytes);

        // then
        Asserts.assertEquals(bufferBytes, simpleBytes);
        Asserts.assertEquals(simpleSerializer.serialize(decoded), simpleBytes);
        Asserts.assertEquals(bufferSerializer.serialize(decoded), simpleBytes);
    }

    @Test
    public void wideAndDeepValuesTest() {
        // given
        MsgPackSimpleSerializer simpleSerializer = new MsgPackSimpleSerializer();
        MsgPackToByteBufferSerializer bufferSerializer = new MsgPackToByteBufferSerializer();
        EzyArray root = EzyEntityFactory.newArray();
        for (int i = 0; i < 100; ++i) {
            root.add(newMixedDeepValue(1000));
        }

        // when
        byte[] simpleBytes = simpleSerializer.serialize(root);
        byte[] bufferBytes = bufferSerializer.serialize(root);

        // then
        Asserts.assertEquals(bufferBytes, simpleBytes);
    }

    @Test
    public void deepValueWithSiblingTest() {
        // given
        MsgPackSimpleSerializer simpleSerializer = new MsgPackSimpleSerializer();
        MsgPackToByteBufferSerializer bufferSerializer = new MsgPackToByteBufferSerializer();
        Object value = newDeepEzyArrays(DEEP);
        byte[] expected = new byte[DEEP + 2];
        expected[0] = (byte) 0x92;
        Arrays.fill(expected, 1, DEEP + 1, (byte) 0x91);
        expected[DEEP + 1] = 1;
        byte[] withString = Arrays.copyOf(expected, expected.length + 2);
        withString[expected.length] = (byte) 0xa1;
        withString[expected.length + 1] = 'x';

        // when
        byte[] simpleBytes = simpleSerializer.serialize(Arrays.asList(value, "x"));
        byte[] bufferBytes = bufferSerializer.serialize(Arrays.asList(value, "x"));

        // then
        Asserts.assertEquals(simpleBytes, withString);
        Asserts.assertEquals(bufferBytes, withString);
    }

    private static void assertSerialized(Object value, byte[] expected) {
        EzyMessageSerializer[] serializers = new EzyMessageSerializer[]{
            new MsgPackSimpleSerializer(),
            new MsgPackToByteBufferSerializer()
        };
        for (EzyMessageSerializer serializer : serializers) {
            byte[] actual = serializer.serialize(value);
            Asserts.assertEquals(actual, expected);
        }
    }

    private static EzyArray newDeepEzyArrays(int depth) {
        Object value = 1;
        EzyArray array = null;
        for (int i = 0; i < depth; ++i) {
            array = EzyEntityFactory.newArray();
            array.add(value);
            value = array;
        }
        return array;
    }

    private static EzyObject newDeepEzyObjects(int depth) {
        Object value = 1;
        EzyObject object = null;
        for (int i = 0; i < depth; ++i) {
            object = EzyEntityFactory.newObject();
            object.put("a", value);
            value = object;
        }
        return object;
    }

    private static EzyArray newMixedDeepValue(int depth) {
        Object value = "leaf";
        for (int i = 0; i < depth; ++i) {
            EzyObject object = EzyEntityFactory.newObject();
            object.put("i", i);
            object.put("v", value);
            object.put("n", null);
            EzyArray array = EzyEntityFactory.newArray();
            array.add(object);
            array.add(i % 2 == 0);
            array.add(new int[]{i, i + 1});
            value = array;
        }
        return (EzyArray) value;
    }

    private static byte[] newDeepArrayBytes(int depth) {
        byte[] bytes = new byte[depth + 1];
        Arrays.fill(bytes, (byte) 0x91);
        bytes[depth] = 1;
        return bytes;
    }

    private static byte[] newDeepMapBytes(int depth) {
        byte[] bytes = new byte[depth * 3 + 1];
        for (int i = 0; i < depth; ++i) {
            bytes[i * 3] = (byte) 0x81;
            bytes[i * 3 + 1] = (byte) 0xa1;
            bytes[i * 3 + 2] = 'a';
        }
        bytes[depth * 3] = 1;
        return bytes;
    }
}
