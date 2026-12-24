package com.tvd12.ezyfox.binding.impl;

import com.tvd12.ezyfox.binding.EzyReader;
import com.tvd12.ezyfox.binding.EzyUnmarshaller;
import com.tvd12.ezyfox.binding.EzyUnwrapper;
import com.tvd12.ezyfox.binding.exception.EzyUnmarshalDepthException;
import com.tvd12.ezyfox.binding.reader.*;
import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.io.EzyMaps;
import com.tvd12.ezyfox.reflect.EzyTypes;
import com.tvd12.ezyfox.util.EzyCollectionFactory;
import com.tvd12.ezyfox.util.EzyEntityBuilders;
import com.tvd12.ezyfox.util.EzyMapFactory;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings({"unchecked", "rawtypes"})
public class EzySimpleUnmarshaller
    extends EzyEntityBuilders
    implements EzyUnmarshaller {

    protected final Map<Class, EzyReader> readersByType;
    protected final Map<Class, EzyReader> readersByObjectType;
    protected final EzyMapFactory mapFactory = new EzyMapFactory();
    protected final EzyCollectionFactory collectionFactory = new EzyCollectionFactory();
    protected Map<Class, EzyUnwrapper> unwrappersByObjectType;
    protected final int maxDepth;

    public static final int DEFAULT_MAX_DEPTH = 500;

    public EzySimpleUnmarshaller() {
        this(DEFAULT_MAX_DEPTH);
    }

    public EzySimpleUnmarshaller(int maxDepth) {
        this.maxDepth = maxDepth > 0 ? maxDepth : DEFAULT_MAX_DEPTH;
        this.readersByObjectType = defaultReaders();
        this.readersByType = defaultReadersByType();
        this.unwrappersByObjectType = new ConcurrentHashMap<>();
    }

    public void addReader(EzyReader reader) {
        readersByType.put(reader.getClass(), reader);
        Class<?> objectType = reader.getObjectType();
        if (objectType != null) {
            readersByObjectType.put(objectType, reader);
        }
    }

    public void addReader(Class type, EzyReader reader) {
        readersByObjectType.put(type, reader);
        readersByType.put(reader.getClass(), reader);
    }

    public void addReaders(Iterable<EzyReader> readers) {
        for (EzyReader reader : readers) {
            this.addReader(reader);
        }
    }

    public void addReaders(Map<Class, EzyReader> readers) {
        readers.keySet().forEach(key -> addReader(key, readers.get(key)));
    }

    public void addUnwrapper(Class type, EzyUnwrapper unwrapper) {
        unwrappersByObjectType.put(type, unwrapper);
    }

    public void addUnwrappers(Map<Class, EzyUnwrapper> unwrappers) {
        unwrappers.keySet().forEach(key -> addUnwrapper(key, unwrappers.get(key)));
    }

    @Override
    public boolean containsUnwrapper(Class objectType) {
        return unwrappersByObjectType.containsKey(objectType);
    }

    @Override
    public void unwrap(Object value, Object output) {
        new Session().unwrap(value, output);
    }

    @Override
    public <T> T unmarshal(Object value, Class<T> outType) {
        return new Session().unmarshal(value, outType);
    }

    @Override
    public <T> T unmarshal(Class<? extends EzyReader> readerClass, Object value) {
        return new Session().unmarshal(readerClass, value);
    }

    @Override
    public <K, V> Map<K, V> unmarshalMap(
        Object value,
        Class mapType,
        Class<K> keyType,
        Class<V> valueType
    ) {
        return new Session().unmarshalMap(value, mapType, keyType, valueType);
    }

    @Override
    public <T> Collection<T> unmarshalCollection(
        Object value,
        Class collectionType,
        Class<T> itemType
    ) {
        return new Session().unmarshalCollection(value, collectionType, itemType);
    }

    private void doUnwrap(EzyUnmarshaller session, Object value, Object output) {
        EzyUnwrapper unwrapper = unwrappersByObjectType.get(output.getClass());
        if (unwrapper != null) {
            unwrapper.unwrap(session, value, output);
        }
    }

    private <T> T doUnmarshal(EzyUnmarshaller session, Object value, Class<T> outType) {
        if (value == null) {
            return null;
        }
        EzyReader reader = EzyMaps.getValue(readersByObjectType, outType);
        if (reader != null) {
            return (T) reader.read(session, value);
        }
        if (outType.isArray()) {
            return (T) readArray(session, value, outType.getComponentType());
        }
        if (outType.isEnum()) {
            return (T) Enum.valueOf((Class<Enum>) outType, value.toString());
        }
        if (outType.isAssignableFrom(value.getClass())) {
            return (T) value;
        }
        throw new IllegalArgumentException("has no reader for " + outType);
    }

    private <T> T doUnmarshalByReader(
        EzyUnmarshaller session,
        Class<? extends EzyReader> readerClass,
        Object value
    ) {
        if (value == null) {
            return null;
        }
        EzyReader reader = readersByType.get(readerClass);
        if (reader != null) {
            return (T) reader.read(session, value);
        }
        throw new IllegalArgumentException("can't unmarshal value " +
            value + ", " + readerClass.getName() + " is not reader class");
    }

    private <K, V> Map<K, V> doUnmarshalMap(
        EzyUnmarshaller session,
        Object value,
        Class mapType,
        Class<K> keyType,
        Class<V> valueType
    ) {
        Map map = mapFactory.newMap(mapType);
        EzyObject object = (EzyObject) value;
        for (Object key : object.keySet()) {
            map.put(
                session.unmarshal(key, keyType),
                session.unmarshal((Object) object.get(key), valueType)
            );
        }
        return map;
    }

    private <T> Collection<T> doUnmarshalCollection(
        EzyUnmarshaller session,
        Object value,
        Class collectionType,
        Class<T> itemType
    ) {
        Iterator iterator = value instanceof Collection
            ? ((Collection) value).iterator()
            : ((EzyArray) value).iterator();
        Collection<T> collection = collectionFactory.newCollection(collectionType);
        while (iterator.hasNext()) {
            collection.add(session.unmarshal(iterator.next(), itemType));
        }
        return collection;
    }

    private Map<Class, EzyReader> defaultReadersByType() {
        Map<Class, EzyReader> map = new ConcurrentHashMap<>();
        readersByObjectType.values().forEach(w -> map.put(w.getClass(), w));
        return map;
    }

    private Map<Class, EzyReader> defaultReaders() {
        Map<Class, EzyReader> map = new ConcurrentHashMap<>();
        Set<Class> normalTypes = EzyTypes.NON_ARRAY_TYPES;
        for (Class normalType : normalTypes) {
            map.put(normalType, EzyDefaultReader.getInstance());
        }
        map.put(byte.class, EzyByteReader.getInstance());
        map.put(char.class, EzyCharacterReader.getInstance());
        map.put(double.class, EzyDoubleReader.getInstance());
        map.put(float.class, EzyFloatReader.getInstance());
        map.put(int.class, EzyIntegerReader.getInstance());
        map.put(long.class, EzyLongReader.getInstance());
        map.put(short.class, EzyShortReader.getInstance());
        map.put(Byte.class, EzyByteReader.getInstance());
        map.put(Character.class, EzyCharacterReader.getInstance());
        map.put(Double.class, EzyDoubleReader.getInstance());
        map.put(Float.class, EzyFloatReader.getInstance());
        map.put(Integer.class, EzyIntegerReader.getInstance());
        map.put(Long.class, EzyLongReader.getInstance());
        map.put(Short.class, EzyShortReader.getInstance());

        map.put(boolean[].class, EzyPrimitiveBooleanArrayReader.getInstance());
        map.put(byte[].class, EzyPrimitiveByteArrayReader.getInstance());
        map.put(char[].class, EzyPrimitiveCharArrayReader.getInstance());
        map.put(double[].class, EzyPrimitiveDoubleArrayReader.getInstance());
        map.put(float[].class, EzyPrimitiveFloatArrayReader.getInstance());
        map.put(int[].class, EzyPrimitiveIntArrayReader.getInstance());
        map.put(long[].class, EzyPrimitiveLongArrayReader.getInstance());
        map.put(short[].class, EzyPrimitiveShortArrayReader.getInstance());
        map.put(Boolean[].class, EzyWrapperBooleanArrayReader.getInstance());
        map.put(Byte[].class, EzyWrapperByteArrayReader.getInstance());
        map.put(Character[].class, EzyWrapperCharacterArrayReader.getInstance());
        map.put(Double[].class, EzyWrapperDoubleArrayReader.getInstance());
        map.put(Float[].class, EzyWrapperFloatArrayReader.getInstance());
        map.put(Integer[].class, EzyWrapperIntegerArrayReader.getInstance());
        map.put(Long[].class, EzyWrapperLongArrayReader.getInstance());
        map.put(Short[].class, EzyWrapperShortArrayReader.getInstance());
        map.put(String[].class, EzyStringArrayReader.getInstance());

        map.put(Date.class, EzyDateReader.getInstance());
        map.put(Class.class, EzyClassReader.getInstance());
        map.put(LocalDate.class, EzyLocalDateReader.getInstance());
        map.put(LocalDateTime.class, EzyLocalDateTimeReader.getInstance());
        map.put(UUID.class, EzyUuidReader.getInstance());
        map.put(BigDecimal.class, EzyBigDecimalReader.getInstance());
        map.put(BigInteger.class, EzyBigIntegerReader.getInstance());
        map.put(EzyArray.class, EzyDefaultReader.getInstance());
        map.put(EzyObject.class, EzyDefaultReader.getInstance());
        map.put(Map.class, EzyMapReader.getInstance());
        map.put(HashMap.class, EzyMapReader.getInstance());
        map.put(TreeMap.class, EzyTreeMapReader.getInstance());
        map.put(ConcurrentHashMap.class, EzyConcurrentHashMapReader.getInstance());
        map.put(List.class, EzyListReader.getInstance());
        map.put(Set.class, EzySetReader.getInstance());
        map.put(ArrayList.class, EzyListReader.getInstance());
        map.put(HashSet.class, EzySetReader.getInstance());
        map.put(Collection.class, EzyListReader.getInstance());
        return map;
    }

    private Object readArray(
        EzyUnmarshaller session,
        Object array,
        Class componentType
    ) {
        if (array instanceof EzyArray) {
            return readArrayByArray(session, (EzyArray) array, componentType);
        } else if (array instanceof Collection) {
            return readArrayByCollection(session, (Collection) array, componentType);
        }
        return array;
    }

    private Object readArrayByArray(
        EzyUnmarshaller session,
        EzyArray array,
        Class componentType
    ) {
        Object[] answer = (Object[]) Array.newInstance(componentType, array.size());
        for (int i = 0; i < array.size(); ++i) {
            answer[i] = session.unmarshal((Object) array.get(i), componentType);
        }
        return answer;
    }

    private Object readArrayByCollection(
        EzyUnmarshaller session,
        Collection collection,
        Class componentType
    ) {
        Object[] answer = (Object[]) Array.newInstance(componentType, collection.size());
        int index = 0;
        for (Object item : collection) {
            answer[index++] = session.unmarshal(item, componentType);
        }
        return answer;
    }

    private final class Session implements EzyUnmarshaller {

        private int depth;

        @Override
        public boolean containsUnwrapper(Class objectType) {
            return EzySimpleUnmarshaller.this.containsUnwrapper(objectType);
        }

        @Override
        public void unwrap(Object value, Object output) {
            enter();
            try {
                doUnwrap(this, value, output);
            } finally {
                --depth;
            }
        }

        @Override
        public <T> T unmarshal(Object value, Class<T> outType) {
            enter();
            try {
                return doUnmarshal(this, value, outType);
            } finally {
                --depth;
            }
        }

        @Override
        public <T> T unmarshal(Class<? extends EzyReader> readerClass, Object value) {
            enter();
            try {
                return doUnmarshalByReader(this, readerClass, value);
            } finally {
                --depth;
            }
        }

        @Override
        public <K, V> Map<K, V> unmarshalMap(
            Object value,
            Class mapType,
            Class<K> keyType,
            Class<V> valueType
        ) {
            enter();
            try {
                return doUnmarshalMap(this, value, mapType, keyType, valueType);
            } finally {
                --depth;
            }
        }

        @Override
        public <T> Collection<T> unmarshalCollection(
            Object value,
            Class collectionType,
            Class<T> itemType
        ) {
            enter();
            try {
                return doUnmarshalCollection(this, value, collectionType, itemType);
            } finally {
                --depth;
            }
        }

        private void enter() {
            if (depth >= maxDepth) {
                throw new EzyUnmarshalDepthException(maxDepth);
            }
            ++depth;
        }
    }
}
