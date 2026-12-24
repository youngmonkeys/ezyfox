package com.tvd12.ezyfox.testing.reflect;

import com.tvd12.ezyfox.reflect.EzyClasses;
import com.tvd12.test.assertion.Asserts;
import com.tvd12.test.base.BaseTest;
import org.testng.annotations.Test;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static com.tvd12.ezyfox.reflect.EzyClasses.isAnnotationPresentIncludeSuper;

public class EzyClassesTest extends BaseTest {

    @Test
    public void test() {
        EzyClasses.newInstance(String.class.getName());
        EzyClasses.newInstance(String.class.getName(), getClass().getClassLoader());
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test1() {
        EzyClasses.newInstance("aaa");
        EzyClasses.newInstance("aaa", getClass().getClassLoader());
    }

    @Test
    public void test2() throws Exception {
        Constructor<ClassA> constructor = EzyClasses.getConstructor(ClassA.class);
        EzyClasses.newInstance(constructor);
        EzyClasses.newInstance(ClassA.class);
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test3() {
        EzyClasses.newInstance("A 1", getClass().getClassLoader());
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test4() {
        EzyClasses.getClass("A 1", getClass().getClassLoader());
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test5() {
        EzyClasses.newInstance(ClassB.class);
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test6() throws Exception {
        Constructor<ClassB> c = ClassB.class.getConstructor(String.class);
        EzyClasses.newInstance(c);
    }

    @Test(expectedExceptions = {IllegalArgumentException.class})
    public void test7() {
        EzyClasses.getConstructor(ClassB.class);
    }

    @Test
    public void newInstanceTest() {
        Asserts.assertNotNull(EzyClasses.newInstance(
            ClassA.class.getName(),
            new Class<?>[]{boolean.class},
            new Object[]{true}));

        Asserts.assertNotNull(EzyClasses.newInstance(
            ClassA.class.getName(),
            new Class<?>[]{String.class},
            new Object[]{true}));
    }

    @Test
    public void isAnnotationPresentIncludeSuperTest() {
        // given
        // when
        boolean actual = isAnnotationPresentIncludeSuper(
            ClassC.class,
            ExampleAnnotation.class
        );

        // then
        Asserts.assertTrue(actual);
    }

    @Override
    public Class<?> getTestClass() {
        return EzyClasses.class;
    }

    @SuppressWarnings("rawtypes")
    @Test
    public void flatInterfacesTest() {
        // when
        Set<Class> actual = EzyClasses.flatInterfaces(DiamondImpl.class);

        // then
        Asserts.assertEquals(
            actual,
            new HashSet<>(Arrays.asList(LeftItf.class, RightItf.class, BaseItf.class))
        );
    }

    @SuppressWarnings("rawtypes")
    @Test
    public void flatInterfacesNoInterfaceTest() {
        // when
        Set<Class> actual = EzyClasses.flatInterfaces(Object.class);

        // then
        Asserts.assertTrue(actual.isEmpty());
    }

    public interface BaseItf {}

    public interface LeftItf extends BaseItf {}

    public interface RightItf extends BaseItf {}

    public static class DiamondImpl implements LeftItf, RightItf {}

    @ExampleAnnotation
    @SuppressWarnings("unused")
    public static class ClassA {
        public ClassA() {}

        public ClassA(boolean encrypted) {}
    }

    @SuppressWarnings("unused")
    public static class ClassB {
        protected ClassB(int a) {}

        public ClassB(String s) {}
    }

    public static class ClassC extends ClassA {}
}
