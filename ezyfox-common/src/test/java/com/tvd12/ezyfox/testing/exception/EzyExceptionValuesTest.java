package com.tvd12.ezyfox.testing.exception;

import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.exception.EzyArrayGetException;
import com.tvd12.ezyfox.exception.EzyExceptionValues;
import com.tvd12.ezyfox.exception.EzyObjectGetException;
import com.tvd12.ezyfox.factory.EzyEntityFactory;
import com.tvd12.test.assertion.Asserts;
import org.testng.annotations.Test;

import java.util.concurrent.TimeUnit;

public class EzyExceptionValuesTest {

    @Test
    public void describeValueTest() {
        // given
        StringBuilder longString = new StringBuilder();
        for (int i = 0; i < 200; ++i) {
            longString.append('a');
        }

        // when
        // then
        Asserts.assertEquals(EzyExceptionValues.describeValue(null), "null");
        Asserts.assertEquals(EzyExceptionValues.describeValue(10), "10");
        Asserts.assertEquals(EzyExceptionValues.describeValue(true), "true");
        Asserts.assertEquals(EzyExceptionValues.describeValue('c'), "c");
        Asserts.assertEquals(EzyExceptionValues.describeValue(TimeUnit.SECONDS), "SECONDS");
        Asserts.assertEquals(EzyExceptionValues.describeValue("abc"), "abc");
        Asserts.assertEquals(
            EzyExceptionValues.describeValue(longString.toString()),
            longString.substring(0, EzyExceptionValues.MAX_STRING_VALUE_LENGTH) + "..."
        );
        Asserts.assertEquals(
            EzyExceptionValues.describeValue(new Object()),
            "(java.lang.Object)"
        );
    }

    @Test
    public void getDeepArrayValueExceptionMessageTest() {
        // given
        EzyArray root = EzyEntityFactory.newArray();
        EzyArray current = root;
        for (int i = 0; i < 100_000; ++i) {
            EzyArray child = EzyEntityFactory.newArray();
            current.add(child);
            current = child;
        }
        EzyArray container = EzyEntityFactory.newArray();
        container.add(root);

        // when
        long startTime = System.currentTimeMillis();
        Throwable e = Asserts.assertThrows(() -> container.get(0, int.class));
        long elapsedTime = System.currentTimeMillis() - startTime;

        // then
        Asserts.assertEqualsType(e, EzyArrayGetException.class);
        Asserts.assertTrue(e.getMessage().startsWith("can't transform value: (com.tvd12.ezyfox.entity."));
        Asserts.assertTrue(elapsedTime < 1000);
    }

    @Test
    public void getDeepObjectValueExceptionMessageTest() {
        // given
        EzyObject root = EzyEntityFactory.newObject();
        EzyObject current = root;
        for (int i = 0; i < 100_000; ++i) {
            EzyObject child = EzyEntityFactory.newObject();
            current.put("a", child);
            current = child;
        }
        EzyObject container = EzyEntityFactory.newObject();
        container.put("name", root);

        // when
        Throwable e = Asserts.assertThrows(() -> container.get("name", String.class));

        // then
        Asserts.assertEqualsType(e, EzyObjectGetException.class);
        Asserts.assertTrue(e.getMessage().startsWith("can't transform value: (com.tvd12.ezyfox.entity."));
    }
}
