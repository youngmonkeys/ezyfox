package com.tvd12.ezyfox.bean.impl;

import com.tvd12.ezyfox.bean.EzyBeanContext;
import com.tvd12.ezyfox.bean.EzyPropertyFetcher;
import com.tvd12.ezyfox.bean.EzySingletonFactory;
import com.tvd12.ezyfox.bean.exception.EzyNewSingletonException;
import com.tvd12.ezyfox.reflect.EzyClass;
import com.tvd12.ezyfox.reflect.EzyField;
import com.tvd12.ezyfox.reflect.EzyMethod;
import com.tvd12.ezyfox.reflect.EzySetterMethod;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tvd12.ezyfox.bean.impl.EzyBeanNameParser.getSingletonName;

@SuppressWarnings("rawtypes")
public abstract class EzySimpleSingletonLoader
    extends EzySimpleObjectBuilder
    implements EzySingletonLoader {

    protected final Object configurator;
    protected final Map<EzyBeanKey, EzyMethod> methodsByKey;
    protected final List<Class<?>> stackCallClasses;

    protected EzySimpleSingletonLoader(
        String beanName,
        EzyClass clazz,
        List<Class<?>> stackCallClasses,
        EzyBeanMetadataCache metadataCache
    ) {
        this(
            beanName,
            clazz,
            null,
            new HashMap<>(),
            stackCallClasses,
            metadataCache
        );
    }

    protected EzySimpleSingletonLoader(
        String beanName,
        EzyClass clazz,
        Object configurator,
        Map<EzyBeanKey, EzyMethod> methodsByKey,
        List<Class<?>> stackCallClasses,
        EzyBeanMetadataCache metadataCache
    ) {
        super(beanName, clazz, metadataCache);
        this.configurator = configurator;
        this.methodsByKey = methodsByKey;
        this.stackCallClasses = stackCallClasses;
    }

    @Override
    public final Object load(EzyBeanContext context) {
        try {
            Object singleton = process(context);
            EzySimpleSingletonFactory singletonFactory =
                (EzySimpleSingletonFactory) context.getSingletonFactory();
            singletonFactory.addCompletedSingleton(singleton);
            return singleton;
        } catch (EzyNewSingletonException | LinkageError e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(
                "can not create singleton of class " + clazz,
                e
            );
        }
    }

    protected Class<?> getSingletonClass() {
        return clazz.getClazz();
    }

    private Object process(EzyBeanContext context) throws Exception {
        EzySingletonFactory factory = context.getSingletonFactory();
        Class[] parameterTypes = getConstructorParameterTypes();
        StringBuilder log = new StringBuilder().append(getSingletonClass());
        detectCircularDependency(parameterTypes, log);
        stackCallClasses.add(getSingletonClass());
        Object singleton = getOrCreateSingleton(context, beanName, parameterTypes);
        Map properties = getAnnotationProperties();
        Object answer = factory.addSingleton(beanName, singleton, properties);
        setPropertiesToFields(singleton, context);
        setPropertiesToMethods(singleton, context);
        setValueToBindingFields(answer, context);
        setValueToBindingMethods(answer, context);
        callPostInit(answer);
        return answer;
    }

    protected Object getOrCreateSingleton(
        EzyBeanContext context,
        String name,
        Class[] parameterTypes
    ) throws Exception {
        EzySingletonFactory factory = context.getSingletonFactory();
        Object singleton = factory.getSingleton(name, getSingletonClass());
        if (singleton == null) {
            singleton = newSingletonByConstructor(context, parameterTypes);
            logger.debug(
                "add singleton with name {} of {}, object = {}",
                name,
                singleton.getClass(),
                singleton
            );
        }
        return singleton;
    }

    private Object getOrCreateSingleton(
        Class type, String beanName,
        EzyBeanContext context
    ) {
        Object singleton = getOrCreateSingletonByNamedMethod(type, beanName, context);
        if (singleton == null) {
            EzySingletonFactory factory = context.getSingletonFactory();
            singleton = factory.getSingleton(beanName, type);
        }
        if (singleton == null) {
            singleton = createNewSingleton(type, beanName, context);
        }
        return singleton;
    }

    private Object getOrCreateSingletonByNamedMethod(
        Class<?> type,
        String beanName,
        EzyBeanContext context
    ) {
        EzyBeanKey key = getSingletonMethodKey(type, beanName);
        if (key == null) {
            return null;
        }
        Object singleton = context.getSingletonFactory().getSingleton(key);
        if (singleton != null) {
            return singleton;
        }
        return loadSingletonByMethod(methodsByKey.remove(key), context);
    }

    protected Map getAnnotationProperties() {
        return EzyKeyValueParser.getSingletonProperties(getSingletonClass());
    }

    protected abstract Object newSingletonByConstructor(
        EzyBeanContext context,
        Class[] parameterTypes
    ) throws Exception;

    private void setPropertiesToFields(
        Object singleton,
        EzyPropertyFetcher fetcher
    ) {
        for (EzyField field : propertyFields) {
            setValueToPropertyField(field, singleton, fetcher);
        }
    }

    @SuppressWarnings("unchecked")
    private void setValueToPropertyField(
        EzyField field,
        Object singleton,
        EzyPropertyFetcher fetcher
    ) {
        if (!field.isWritable()) {
            return;
        }
        String propertyName = getPropertyName(field);
        Object propertyValue = fetcher.getProperty(propertyName, field.getType());
        if (propertyValue != null) {
            if (!field.isPublic()) {
                field.setAccessible(true);
            }
            field.set(singleton, propertyValue);
        }
    }

    private void setPropertiesToMethods(
        Object singleton,
        EzyPropertyFetcher fetcher
    ) {
        for (EzySetterMethod method : propertyMethods) {
            setValueToPropertyMethod(method, singleton, fetcher);
        }
    }

    @SuppressWarnings("unchecked")
    private void setValueToPropertyMethod(
        EzySetterMethod method,
        Object singleton,
        EzyPropertyFetcher fetcher
    ) {
        String propertyName = getPropertyName(method);
        Object propertyValue = fetcher.getProperty(
            propertyName,
            method.getType()
        );
        if (propertyValue != null) {
            method.invoke(singleton, propertyValue);
        }
    }

    private void setValueToBindingFields(
        Object singleton,
        EzyBeanContext context
    ) {
        for (EzyField field : bindingFields) {
            setValueToBindingField(field, singleton, context);
        }
    }

    private void setValueToBindingField(
        EzyField field,
        Object singleton,
        EzyBeanContext context
    ) {
        if (!field.isWritable()) {
            return;
        }
        Object value = getOrCreateSingleton(
            field.getType(), getBeanName(field), context);
        if (!field.isPublic()) {
            field.setAccessible(true);
        }
        field.set(singleton, value);
        logger.debug("{} set field: {} with value: {}", clazz, field.getName(), value);
    }

    private void setValueToBindingMethods(Object singleton, EzyBeanContext context) {
        for (EzySetterMethod method : bindingMethods) {
            setValueToBindingMethod(method, singleton, context);
        }
    }

    private void setValueToBindingMethod(
        EzySetterMethod method,
        Object singleton,
        EzyBeanContext context
    ) {
        Object value = getOrCreateSingleton(
            method.getType(), getBeanName(method), context);
        if (!method.isPublic()) {
            method.setAccessible(true);
        }
        method.invoke(singleton, value);
        logger.debug("{} invoke method: {} with value: {}", singleton, method.getName(), value);
    }

    private void callPostInit(Object singleton) {
        List<EzyMethod> methods = getPostInitMethods();
        methods.forEach(m -> m.invoke(singleton));
    }

    protected final Object[] getArguments(Class[] parameterTypes, EzyBeanContext context) {
        Object[] arguments = new Object[parameterTypes.length];
        String[] argumentNames = getConstructorArgumentNames();
        for (int i = 0; i < parameterTypes.length; ++i) {
            arguments[i] = getOrCreateSingleton(parameterTypes[i], argumentNames[i], context);
        }
        return arguments;
    }

    private Object createNewSingleton(
        Class paramType,
        String beanName,
        EzyBeanContext context
    ) {
        EzyBeanKey methodKey = getSingletonMethodKey(paramType);
        if (methodKey != null) {
            return loadSingletonByMethod(methodsByKey.remove(methodKey), context);
        }
        boolean cannotCreate = isAbstractClass(paramType);
        if (!cannotCreate) {
            EzySingletonFactory singletonFactory = context.getSingletonFactory();
            Set<Class> singletonClasses = singletonFactory.getSingletonClasses();
            cannotCreate = !singletonClasses.contains(paramType);
        }
        if (cannotCreate) {
            throw new EzyNewSingletonException(getSingletonClass(), paramType, beanName);
        }
        EzySingletonLoader loader = new EzyByConstructorSingletonLoader(
            beanName,
            metadataCache.getClass(paramType),
            stackCallClasses,
            metadataCache
        );
        return loader.load(context);
    }

    private Object loadSingletonByMethod(
        EzyMethod method,
        EzyBeanContext context
    ) {
        String methodBeanName = getSingletonName(method);
        logger.debug("add singleton {} with method {}", methodBeanName, method);
        EzySingletonLoader loader = new EzyByMethodSingletonLoader(
            methodBeanName,
            method,
            configurator,
            methodsByKey,
            stackCallClasses,
            metadataCache
        );
        return loader.load(context);
    }

    protected final EzyMethod getSingletonMethod(Class<?> type) {
        EzyBeanKey key = getSingletonMethodKey(type);
        return key != null ? methodsByKey.get(key) : null;
    }

    private EzyBeanKey getSingletonMethodKey(Class<?> type, String beanName) {
        for (EzyBeanKey key : methodsByKey.keySet()) {
            if (key.getName().equals(beanName)
                && type.isAssignableFrom(key.getType())
            ) {
                return key;
            }
        }
        return null;
    }

    private EzyBeanKey getSingletonMethodKey(Class<?> type) {
        for (EzyBeanKey key : methodsByKey.keySet()) {
            if (key.getType() == type) {
                return key;
            }
        }
        return null;
    }

    protected void detectCircularDependency(Class[] parameterTypes, StringBuilder log) {
        Set<Class> expandedTypes = new HashSet<>();
        Deque<Iterator<Class>> stack = new ArrayDeque<>();
        stack.push(Arrays.asList(parameterTypes).iterator());
        while (!stack.isEmpty()) {
            Iterator<Class> iterator = stack.peek();
            if (!iterator.hasNext()) {
                stack.pop();
                continue;
            }
            Class paramType = iterator.next();
            log.append(" => ").append(paramType);
            if (paramType.equals(clazz.getClazz())) {
                throw new IllegalStateException("circular dependency detected, " + log);
            }
            if (expandedTypes.add(paramType)) {
                stack.push(Arrays.asList(getConstructorParameterTypes(paramType)).iterator());
            }
        }
    }

    protected Class[] getConstructorParameterTypes(Class clazz) {
        try {
            return metadataCache.getConstructor(clazz).getParameterTypes();
        } catch (Throwable e) {
            return new Class[0];
        }
    }
}
