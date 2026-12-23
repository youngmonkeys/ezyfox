package com.tvd12.ezyfox.testing.util;

import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.ezyfox.util.EzyArrayToList;
import com.tvd12.ezyfox.util.EzyObjectToMap;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EzyEntityToCollectionDeepNestingTest {

    private static final int DEEP = 100_000;

    @Test
    public void deepArraysToListTest() {
        // given
        EzyArray array = newDeepArrays(DEEP);

        // when
        List<?> list = EzyArrayToList.getInstance().toList(array);

        // then
        Object current = list;
        for (int i = 0; i < DEEP; ++i) {
            Asserts.assertTrue(current instanceof List);
            List<?> items = (List<?>) current;
            Asserts.assertEquals(items.size(), 1);
            current = items.get(0);
        }
        Asserts.assertEquals(current, 1);
    }

    @Test
    public void deepObjectsToMapTest() {
        // given
        EzyObject object = newDeepObjects(DEEP);

        // when
        Map<?, ?> map = EzyObjectToMap.getInstance().toMap(object);

        // then
        Object current = map;
        for (int i = 0; i < DEEP; ++i) {
            Asserts.assertTrue(current instanceof Map);
            Map<?, ?> entries = (Map<?, ?>) current;
            Asserts.assertEquals(entries.size(), 1);
            current = entries.get("a");
        }
        Asserts.assertEquals(current, 1);
    }

    @Test
    public void deepMixedEntitiesTest() {
        // given
        Object value = "leaf";
        for (int i = 0; i < DEEP; ++i) {
            if (i % 2 == 0) {
                EzyArray array = EzyEntityFactory.newArray();
                array.add(i);
                array.add((Object) null);
                array.add(value);
                value = array;
            } else {
                EzyObject object = EzyEntityFactory.newObject();
                object.put("i", i);
                object.put("n", null);
                object.put("v", value);
                value = object;
            }
        }
        EzyObject root = (EzyObject) value;

        // when
        Map<?, ?> map = root.toMap();

        // then
        Object current = map;
        for (int i = DEEP - 1; i >= 0; --i) {
            if (i % 2 == 0) {
                Asserts.assertTrue(current instanceof List);
                List<?> list = (List<?>) current;
                Asserts.assertEquals(list.size(), 3);
                Asserts.assertEquals(list.get(0), i);
                Asserts.assertNull(list.get(1));
                current = list.get(2);
            } else {
                Asserts.assertTrue(current instanceof Map);
                Map<?, ?> entries = (Map<?, ?>) current;
                Asserts.assertEquals(entries.size(), 3);
                Asserts.assertEquals(entries.get("i"), i);
                Asserts.assertTrue(entries.containsKey("n"));
                Asserts.assertNull(entries.get("n"));
                current = entries.get("v");
            }
        }
        Asserts.assertEquals(current, "leaf");
    }

    @Test
    public void wideArrayOfDeepValuesTest() {
        // given
        EzyArray root = EzyEntityFactory.newArray();
        for (int i = 0; i < 100; ++i) {
            root.add(newDeepArrays(1000));
        }

        // when
        List<?> list = root.toList();

        // then
        Asserts.assertEquals(list.size(), 100);
        for (Object item : list) {
            Object current = item;
            for (int i = 0; i < 1000; ++i) {
                current = ((List<?>) current).get(0);
            }
            Asserts.assertEquals(current, 1);
        }
    }

    @Test
    public void entityKeysAreConvertedTest() {
        // given
        EzyArray arrayKey = EzyEntityFactory.newArray();
        arrayKey.add(1, 2);
        EzyObject objectKey = EzyEntityFactory.newObject();
        objectKey.put("k", arrayKey.duplicate());
        EzyArray arrayValue = EzyEntityFactory.newArray();
        arrayValue.add("x");
        EzyObject object = EzyEntityFactory.newObject();
        object.put(arrayKey, arrayValue);
        object.put(objectKey, "y");
        object.put("z", null);

        // when
        Map<?, ?> map = object.toMap();

        // then
        Asserts.assertEquals(map.size(), 3);
        Asserts.assertEquals(
            map.get(Arrays.asList(1, 2)),
            new ArrayList<>(Collections.singletonList("x"))
        );
        Asserts.assertEquals(
            map.get(Collections.singletonMap("k", Arrays.asList(1, 2))),
            "y"
        );
        Asserts.assertTrue(map.containsKey("z"));
        Asserts.assertNull(map.get("z"));
    }

    @Test
    public void emptyEntitiesTest() {
        // given
        EzyArray array = EzyEntityFactory.newArray();
        array.add(EzyEntityFactory.newArray());
        array.add(EzyEntityFactory.newObject());

        // when
        List<?> list = array.toList();

        // then
        Asserts.assertEquals(list.size(), 2);
        Asserts.assertEquals(list.get(0), new ArrayList<>());
        Asserts.assertEquals(list.get(1), new HashMap<>());
    }

    private static EzyArray newDeepArrays(int depth) {
        Object value = 1;
        EzyArray array = null;
        for (int i = 0; i < depth; ++i) {
            array = EzyEntityFactory.newArray();
            array.add(value);
            value = array;
        }
        return array;
    }

    private static EzyObject newDeepObjects(int depth) {
        Object value = 1;
        EzyObject object = null;
        for (int i = 0; i < depth; ++i) {
            object = EzyEntityFactory.newObject();
            object.put("a", value);
            value = object;
        }
        return object;
    }
}
