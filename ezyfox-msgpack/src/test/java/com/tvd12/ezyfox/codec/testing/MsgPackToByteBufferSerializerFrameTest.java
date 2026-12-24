package com.tvd12.ezyfox.codec.testing;

import com.tvd12.ezyfox.codec.MsgPackToByteBufferSerializer;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyCodecException;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

@SuppressWarnings({"rawtypes", "unchecked"})
public class MsgPackToByteBufferSerializerFrameTest {

    private final ExMsgPackToByteBufferSerializer serializer =
        new ExMsgPackToByteBufferSerializer();

    @Test
    public void containerParserParseTest() {
        Map<Object, Object> map = newMap();
        List<Object> list = newList();
        EzyObject object = newObject();
        EzyArray array = newArray();

        Asserts.assertEquals(
            toBytes(serializer.parseByParser(HashMap.class, map)),
            serializer.serialize(map)
        );
        Asserts.assertEquals(
            toBytes(serializer.parseByParser(ArrayList.class, list)),
            serializer.serialize(list)
        );
        Asserts.assertEquals(
            toBytes(serializer.parseByParser(EzyObject.class, object)),
            serializer.serialize(newMap())
        );
        Asserts.assertEquals(
            toBytes(serializer.parseByParser(EzyArray.class, array)),
            serializer.serialize(newList())
        );
    }

    @Test
    public void protectedParseMethodsTest() {
        byte[] expectedMap = serializer.serialize(newMap());
        byte[] expectedList = serializer.serialize(newList());

        Asserts.assertEquals(toBytes(serializer.parseMap((Object) newMap())), expectedMap);
        Asserts.assertEquals(toBytes(serializer.parseMap(newMap())), expectedMap);
        Asserts.assertEquals(toBytes(serializer.parseObject((Object) newObject())), expectedMap);
        Asserts.assertEquals(
            toBytes(serializer.parseEntries((Set) newMap().entrySet())),
            expectedMap
        );
        Asserts.assertEquals(toBytes(serializer.parseArray((Object) newArray())), expectedList);
        Asserts.assertEquals(toBytes(serializer.parseArray(newArray())), expectedList);
        Asserts.assertEquals(
            toBytes(serializer.parseArray(newList().iterator(), 3)),
            expectedList
        );
        Asserts.assertEquals(
            toBytes(serializer.parseCollection((Object) newList())),
            expectedList
        );
        Asserts.assertEquals(toBytes(serializer.parseCollection(newList())), expectedList);
        Asserts.assertEquals(toBytes(serializer.parseIterable(newList(), 3)), expectedList);
    }

    @Test
    public void nullItemInContainerTest() {
        byte[] actual = serializer.serialize(Arrays.asList(1, null, "a"));

        Asserts.assertEquals(
            actual,
            new byte[]{(byte) 0x93, 0x01, (byte) 0xc0, (byte) 0xa1, 'a'}
        );
    }

    @Test
    public void nullKeyAndValueInMapTest() {
        Map<Object, Object> map = new HashMap<>();
        map.put(null, null);

        byte[] actual = serializer.serialize(map);

        Asserts.assertEquals(
            actual,
            new byte[]{(byte) 0x81, (byte) 0xc0, (byte) 0xc0}
        );
    }

    @Test
    public void nullValueTest() {
        Asserts.assertEquals(serializer.serialize(null), new byte[]{(byte) 0xc0});
    }

    @Test
    public void noParserTest() {
        Throwable e = Asserts.assertThrows(() -> serializer.serialize(new Object()));

        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void noParserInContainerTest() {
        List<Object> list = Arrays.asList(1, new Object());

        Throwable e = Asserts.assertThrows(() -> serializer.serialize(list));

        Asserts.assertEqualsType(e, EzyCodecException.class);
    }

    @Test
    public void noParserFallbackTest() {
        FallbackSerializer fallbackSerializer = new FallbackSerializer();
        Object value = new Object();

        byte[] actual = fallbackSerializer.serialize(value);
        byte[] actualInArray = fallbackSerializer.serialize(Arrays.asList(1, value));

        Asserts.assertEquals(actual, serializer.serialize("fallback"));
        Asserts.assertEquals(actualInArray, serializer.serialize(Arrays.asList(1, "fallback")));
    }

    private static byte[] toBytes(ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }

    private static Map<Object, Object> newMap() {
        Map<Object, Object> map = new HashMap<>();
        map.put("a", Arrays.asList(1, 2));
        return map;
    }

    private static List<Object> newList() {
        List<Object> list = new ArrayList<>();
        list.add(1);
        list.add(Arrays.asList(2, 3));
        list.add(Collections.singletonMap("b", 4));
        return list;
    }

    private static EzyObject newObject() {
        EzyObject object = EzyEntityFactory.newObject();
        object.put("a", Arrays.asList(1, 2));
        return object;
    }

    private static EzyArray newArray() {
        EzyArray array = EzyEntityFactory.newArray();
        array.add(1);
        array.add((Object) Arrays.asList(2, 3));
        array.add(Collections.singletonMap("b", 4));
        return array;
    }

    private static class ExMsgPackToByteBufferSerializer extends MsgPackToByteBufferSerializer {

        ByteBuffer parseByParser(Class<?> type, Object value) {
            return parseWithParser(getParser(type), value);
        }

        @Override
        public ByteBuffer parseMap(Object map) {
            return super.parseMap(map);
        }

        @Override
        public ByteBuffer parseMap(Map map) {
            return super.parseMap(map);
        }

        @Override
        public ByteBuffer parseObject(Object obj) {
            return super.parseObject(obj);
        }

        @Override
        public ByteBuffer parseArray(Object array) {
            return super.parseArray(array);
        }

        @Override
        public ByteBuffer parseArray(EzyArray array) {
            return super.parseArray(array);
        }

        @Override
        public ByteBuffer parseArray(Iterator iterator, int size) {
            return super.parseArray(iterator, size);
        }

        @Override
        public ByteBuffer parseCollection(Object coll) {
            return super.parseCollection(coll);
        }

        @Override
        public ByteBuffer parseCollection(Collection coll) {
            return super.parseCollection(coll);
        }

        @Override
        public ByteBuffer parseIterable(Iterable iterable, int size) {
            return super.parseIterable(iterable, size);
        }

        @Override
        public ByteBuffer parseEntries(Set<Entry<Object, Object>> entries) {
            return super.parseEntries(entries);
        }
    }

    private static class FallbackSerializer extends MsgPackToByteBufferSerializer {

        @Override
        protected ByteBuffer parseWithNoParser(Object value) {
            return parseString("fallback");
        }
    }
}
