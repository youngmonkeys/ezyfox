package com.tvd12.ezyfox.testing.performance;

import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyArrayGetException;
import com.tvd12.ezyfox.exception.EzyObjectGetException;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.test.assertion.Asserts;
import org.testng.Assert;
import org.testng.annotations.Test;

public class EzyDeepEntityGetExceptionPerformanceTest {

    private static final int LOOP = 50;
    private static final long MAX_MILLIS = 1000;

    @Test
    public void getWrongTypeFromDeepArrayTest() {
        for (int depth : new int[] {4_095, 8_191, 100_000}) {
            // given
            EzyArray container = EzyEntityFactory.newArray();
            container.add(newDeepArray(depth));

            // when
            long startTime = System.currentTimeMillis();
            for (int i = 0; i < LOOP; ++i) {
                Throwable e = Asserts.assertThrows(() -> container.get(0, int.class));
                Asserts.assertEqualsType(e, EzyArrayGetException.class);
            }
            long elapsedTime = System.currentTimeMillis() - startTime;

            // then
            Assert.assertTrue(
                elapsedTime < MAX_MILLIS,
                "depth " + depth + ": " + LOOP + " exceptions took: " + elapsedTime + " ms"
            );
        }
    }

    @Test
    public void getWrongTypeFromDeepObjectTest() {
        for (int depth : new int[] {1_365, 10_922, 100_000}) {
            // given
            EzyObject container = EzyEntityFactory.newObject();
            container.put("name", newDeepObject(depth));

            // when
            long startTime = System.currentTimeMillis();
            for (int i = 0; i < LOOP; ++i) {
                Throwable e = Asserts.assertThrows(() -> container.get("name", String.class));
                Asserts.assertEqualsType(e, EzyObjectGetException.class);
            }
            long elapsedTime = System.currentTimeMillis() - startTime;

            // then
            Assert.assertTrue(
                elapsedTime < MAX_MILLIS,
                "depth " + depth + ": " + LOOP + " exceptions took: " + elapsedTime + " ms"
            );
        }
    }

    private static EzyArray newDeepArray(int depth) {
        EzyArray root = EzyEntityFactory.newArray();
        EzyArray current = root;
        for (int i = 0; i < depth; ++i) {
            EzyArray child = EzyEntityFactory.newArray();
            current.add(child);
            current = child;
        }
        return root;
    }

    private static EzyObject newDeepObject(int depth) {
        EzyObject root = EzyEntityFactory.newObject();
        EzyObject current = root;
        for (int i = 0; i < depth; ++i) {
            EzyObject child = EzyEntityFactory.newObject();
            current.put("a", child);
            current = child;
        }
        return root;
    }
}
