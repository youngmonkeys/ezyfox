package com.tvd12.ezyfox.codec;

import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyArrayList;
import com.tvd12.ezyfox.entity.EzyHashMap;
import com.tvd12.ezyfox.entity.EzyObject;
import com.tvd12.ezyfox.function.EzyParser;
import com.tvd12.ezyfox.io.EzyByteBuffers;
import com.tvd12.ezyfox.io.EzyCastToByte;
import com.tvd12.ezyfox.io.EzyDataConverter;
import com.tvd12.ezyfox.io.EzyStrings;
import com.tvd12.ezyfox.util.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.Map.Entry;

@SuppressWarnings({"MethodCount", "OverloadMethodsDeclarationOrder"})
public class MsgPackToByteBufferSerializer
    extends EzyAbstractToByteBufferSerializer
    implements EzyCastToByte {

    protected final MsgPackIntSerializer intSerializer;
    protected final MsgPackFloatSerializer floatSerializer;
    protected final MsgPackDoubleSerializer doubleSerializer;
    protected final MsgPackBinSizeSerializer binSizeSerializer;
    protected final MsgPackMapSizeSerializer mapSizeSerializer;
    protected final MsgPackArraySizeSerializer arraySizeSerializer;
    protected final MsgPackStringSizeSerializer stringSizeSerializer;

    public MsgPackToByteBufferSerializer() {
        this.intSerializer = MsgPackIntSerializer.getInstance();
        this.floatSerializer = MsgPackFloatSerializer.getInstance();
        this.doubleSerializer = MsgPackDoubleSerializer.getInstance();
        this.binSizeSerializer = MsgPackBinSizeSerializer.getInstance();
        this.mapSizeSerializer = MsgPackMapSizeSerializer.getInstance();
        this.arraySizeSerializer = MsgPackArraySizeSerializer.getInstance();
        this.stringSizeSerializer = MsgPackStringSizeSerializer.getInstance();
    }

    @Override
    public ByteBuffer write(Object value) {
        List<ByteBuffer> buffers = new ArrayList<>();
        writeFrames(writeItem(value, null, buffers), buffers);
        return buffers.size() == 1 ? buffers.get(0) : merge(buffers);
    }

    @Override
    protected void addParsers(Map<Class<?>, EzyParser<Object, ByteBuffer>> parsers) {
        parsers.put(Boolean.class, this::parseBoolean);
        parsers.put(Byte.class, this::parseByte);
        parsers.put(Character.class, this::parseChar);
        parsers.put(Double.class, this::parseDouble);
        parsers.put(Float.class, this::parseFloat);
        parsers.put(Integer.class, this::parseInt);
        parsers.put(Long.class, this::parseInt);
        parsers.put(Short.class, this::parseShort);
        parsers.put(String.class, this::parseString);

        parsers.put(boolean[].class, this::parsePrimitiveBooleans);
        parsers.put(byte[].class, this::parseBin);
        parsers.put(char[].class, this::parsePrimitiveChars);
        parsers.put(double[].class, this::parsePrimitiveDoubles);
        parsers.put(float[].class, this::parsePrimitiveFloats);
        parsers.put(int[].class, this::parsePrimitiveInts);
        parsers.put(long[].class, this::parsePrimitiveLongs);
        parsers.put(short[].class, this::parsePrimitiveShorts);
        parsers.put(String[].class, this::parseStrings);

        parsers.put(Byte[].class, this::parseWrapperBytes);
        parsers.put(Boolean[].class, this::parseWrapperBooleans);
        parsers.put(Character[].class, this::parseWrapperChars);
        parsers.put(Double[].class, this::parseWrapperDoubles);
        parsers.put(Float[].class, this::parseWrapperFloats);
        parsers.put(Integer[].class, this::parseWrapperInts);
        parsers.put(Long[].class, this::parseWrapperLongs);
        parsers.put(Short[].class, this::parseWrapperShorts);

        EzyParser<Object, ByteBuffer> mapParser = new ContainerParser(this::openMap);
        EzyParser<Object, ByteBuffer> objectParser = new ContainerParser(this::openObject);
        EzyParser<Object, ByteBuffer> arrayParser = new ContainerParser(this::openArray);
        EzyParser<Object, ByteBuffer> collectionParser = new ContainerParser(this::openCollection);
        parsers.put(Map.class, mapParser);
        parsers.put(AbstractMap.class, mapParser);
        parsers.put(HashMap.class, mapParser);
        parsers.put(EzyObject.class, objectParser);
        parsers.put(EzyHashMap.class, objectParser);
        parsers.put(EzyArray.class, arrayParser);
        parsers.put(EzyArrayList.class, arrayParser);
        parsers.put(Collection.class, collectionParser);
        parsers.put(AbstractCollection.class, collectionParser);
        parsers.put(Set.class, collectionParser);
        parsers.put(AbstractSet.class, collectionParser);
        parsers.put(List.class, collectionParser);
        parsers.put(AbstractList.class, collectionParser);
        parsers.put(HashSet.class, collectionParser);
        parsers.put(ArrayList.class, collectionParser);

        parsers.put(BigInteger.class, this::parseValueToString);
        parsers.put(BigDecimal.class, this::parseBigDecimalToString);
        parsers.put(UUID.class, this::parseValueToString);
    }

    // ================= primitive array ==================
    protected ByteBuffer parsePrimitiveBooleans(Object array) {
        return parseBooleans((boolean[]) array);
    }

    protected ByteBuffer parseBooleans(boolean[] array) {
        return parseArray(EzyBoolsIterator.wrap(array), array.length);
    }

    protected ByteBuffer parsePrimitiveChars(Object array) {
        return parseChars((char[]) array);
    }

    protected ByteBuffer parseChars(char[] array) {
        return parseBin(EzyDataConverter.charArrayToByteArray(array));
    }

    protected ByteBuffer parsePrimitiveDoubles(Object array) {
        return parseDoubles((double[]) array);
    }

    protected ByteBuffer parseDoubles(double[] array) {
        return parseArray(EzyDoublesIterator.wrap(array), array.length);
    }

    protected ByteBuffer parsePrimitiveFloats(Object array) {
        return parseFloats((float[]) array);
    }

    protected ByteBuffer parseFloats(float[] array) {
        return parseArray(EzyFloatsIterator.wrap(array), array.length);
    }

    protected ByteBuffer parsePrimitiveInts(Object array) {
        return parseInts((int[]) array);
    }

    protected ByteBuffer parseInts(int[] array) {
        return parseArray(EzyIntsIterator.wrap(array), array.length);
    }

    protected ByteBuffer parsePrimitiveLongs(Object array) {
        return parseLongs((long[]) array);
    }

    protected ByteBuffer parseLongs(long[] array) {
        return parseArray(EzyLongsIterator.wrap(array), array.length);
    }

    protected ByteBuffer parsePrimitiveShorts(Object array) {
        return parseShorts((short[]) array);
    }

    protected ByteBuffer parseShorts(short[] array) {
        return parseArray(EzyShortsIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseStrings(Object array) {
        return parseStrings((String[]) array);
    }

    protected ByteBuffer parseStrings(String[] array) {
        return parseArray(EzyStringsIterator.wrap(array), array.length);
    }

    //===================== wrapper array ====================
    protected ByteBuffer parseWrapperBooleans(Object array) {
        return parseBooleans((Boolean[]) array);
    }

    protected ByteBuffer parseBooleans(Boolean[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseWrapperBytes(Object array) {
        return parseBytes((Byte[]) array);
    }

    protected ByteBuffer parseBytes(Byte[] array) {
        return parseBin(EzyDataConverter.toPrimitiveByteArray(array));
    }

    protected ByteBuffer parseWrapperChars(Object array) {
        return parseChars((Character[]) array);
    }

    protected ByteBuffer parseChars(Character[] array) {
        return parseBin(EzyDataConverter.charWrapperArrayToPrimitiveByteArray(array));
    }

    protected ByteBuffer parseWrapperDoubles(Object array) {
        return parseDoubles((Double[]) array);
    }

    protected ByteBuffer parseDoubles(Double[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseWrapperFloats(Object array) {
        return parseFloats((Float[]) array);
    }

    protected ByteBuffer parseFloats(Float[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseWrapperInts(Object array) {
        return parseInts((Integer[]) array);
    }

    protected ByteBuffer parseInts(Integer[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseWrapperLongs(Object array) {
        return parseLongs((Long[]) array);
    }

    protected ByteBuffer parseLongs(Long[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseWrapperShorts(Object array) {
        return parseShorts((Short[]) array);
    }

    protected ByteBuffer parseShorts(Short[] array) {
        return parseArray(EzyWrapperIterator.wrap(array), array.length);
    }

    protected ByteBuffer parseBoolean(Object value) {
        return parseBoolean((Boolean) value);
    }

    protected ByteBuffer parseBoolean(Boolean value) {
        return value ? parseTrue() : parseFalse();
    }

    protected ByteBuffer parseFalse() {
        return ByteBuffer.wrap(new byte[]{cast(0xc2)});
    }

    protected ByteBuffer parseTrue() {
        return ByteBuffer.wrap(new byte[]{cast(0xc3)});
    }

    protected ByteBuffer parseByte(Object value) {
        return parseByte((Byte) value);
    }

    protected ByteBuffer parseByte(Byte value) {
        return parseInt(value.intValue());
    }

    protected ByteBuffer parseChar(Object value) {
        return parseChar((Character) value);
    }

    protected ByteBuffer parseChar(Character value) {
        return parseByte((byte) value.charValue());
    }

    protected ByteBuffer parseDouble(Object value) {
        return parseDouble((Double) value);
    }

    protected ByteBuffer parseDouble(Double value) {
        return ByteBuffer.wrap(doubleSerializer.serialize(value));
    }

    protected ByteBuffer parseFloat(Object value) {
        return parseFloat((Float) value);
    }

    protected ByteBuffer parseFloat(Float value) {
        return ByteBuffer.wrap(floatSerializer.serialize(value));
    }

    protected ByteBuffer parseInt(Object value) {
        return ByteBuffer.wrap(intSerializer.serialize(((Number) value).longValue()));
    }

    protected ByteBuffer parseShort(Object value) {
        return parseShort((Short) value);
    }

    protected ByteBuffer parseShort(Short value) {
        return parseInt(value.intValue());
    }

    protected ByteBuffer parseString(Object string) {
        return parseString((String) string);
    }

    protected ByteBuffer parseString(String string) {
        ByteBuffer[] buffers = new ByteBuffer[2];
        buffers[1] = ByteBuffer.wrap(EzyStrings.getUtfBytes(string));
        buffers[0] = ByteBuffer.wrap(parseStringSize(buffers[1].remaining()));
        return EzyByteBuffers.merge(buffers);
    }

    @SuppressWarnings({"rawtypes"})
    protected ByteBuffer parseMap(Object map) {
        return parseMap((Map) map);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected ByteBuffer parseMap(Map map) {
        return parseEntries(map.entrySet());
    }

    protected ByteBuffer parseObject(Object obj) {
        return parseEntries(((EzyObject) obj).entrySet());
    }

    protected ByteBuffer parseArray(Object array) {
        return parseArray((EzyArray) array);
    }

    protected ByteBuffer parseArray(EzyArray array) {
        return parseArray(array.iterator(), array.size());
    }

    @SuppressWarnings("rawtypes")
    protected ByteBuffer parseArray(Iterator iterator, int size) {
        List<ByteBuffer> buffers = new ArrayList<>();
        writeFrames(openIterator(iterator, size, null, buffers), buffers);
        return merge(buffers);
    }

    @SuppressWarnings({"rawtypes"})
    protected ByteBuffer parseCollection(Object coll) {
        return parseCollection((Collection) coll);
    }

    @SuppressWarnings({"rawtypes"})
    protected ByteBuffer parseCollection(Collection coll) {
        return parseIterable(coll, coll.size());
    }

    protected ByteBuffer parseNil() {
        return ByteBuffer.wrap(new byte[]{cast(0xc0)});
    }

    protected ByteBuffer parseBin(Object bin) {
        return parseBin((byte[]) bin);
    }

    protected ByteBuffer parseBin(byte[] bin) {
        ByteBuffer[] buffers = new ByteBuffer[2];
        buffers[0] = ByteBuffer.wrap(parseBinSize(bin.length));
        buffers[1] = ByteBuffer.wrap(bin);
        return EzyByteBuffers.merge(buffers);
    }

    protected byte[] parseBinSize(int size) {
        return binSizeSerializer.serialize(size);
    }

    protected byte[] parseStringSize(int size) {
        return stringSizeSerializer.serialize(size);
    }

    @SuppressWarnings("rawtypes")
    protected ByteBuffer parseIterable(Iterable iterable, int size) {
        return parseArray(iterable.iterator(), size);
    }

    protected byte[] parseArraySize(int size) {
        return arraySizeSerializer.serialize(size);
    }

    protected ByteBuffer parseEntries(Set<Entry<Object, Object>> entries) {
        List<ByteBuffer> buffers = new ArrayList<>();
        writeFrames(openEntries(entries, null, buffers), buffers);
        return merge(buffers);
    }

    protected byte[] parseMapSize(int size) {
        return mapSizeSerializer.serialize(size);
    }

    protected ByteBuffer parseBigDecimalToString(Object value) {
        return parseString(((BigDecimal) value).toPlainString());
    }

    protected ByteBuffer parseValueToString(Object value) {
        return parseString(value.toString());
    }

    private WriteFrame writeItem(
        Object value,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        if (value == null) {
            buffers.add(parseNil());
            return parent;
        }
        EzyParser<Object, ByteBuffer> parser = getParser(value.getClass());
        if (parser instanceof ContainerParser) {
            return ((ContainerParser) parser).opener.open(value, parent, buffers);
        }
        buffers.add(
            parser != null
                ? parseWithParser(parser, value)
                : parseWithNoParser(value)
        );
        return parent;
    }

    private void writeFrames(WriteFrame frame, List<ByteBuffer> buffers) {
        WriteFrame current = frame;
        while (current != null) {
            current = writeNext(current, buffers);
        }
    }

    private WriteFrame writeNext(WriteFrame frame, List<ByteBuffer> buffers) {
        if (frame.hasPendingValue) {
            Object value = frame.pendingValue;
            frame.pendingValue = null;
            frame.hasPendingValue = false;
            return writeItem(value, frame, buffers);
        }
        if (!frame.iterator.hasNext()) {
            return frame.parent;
        }
        Object item = frame.iterator.next();
        if (frame.entries) {
            Entry<?, ?> entry = (Entry<?, ?>) item;
            frame.pendingValue = entry.getValue();
            frame.hasPendingValue = true;
            return writeItem(entry.getKey(), frame, buffers);
        }
        return writeItem(item, frame, buffers);
    }

    @SuppressWarnings("unchecked")
    private WriteFrame openMap(
        Object value,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        return openEntries(((Map<Object, Object>) value).entrySet(), parent, buffers);
    }

    private WriteFrame openObject(
        Object value,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        return openEntries(((EzyObject) value).entrySet(), parent, buffers);
    }

    private WriteFrame openArray(
        Object value,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        EzyArray array = (EzyArray) value;
        return openIterator(array.iterator(), array.size(), parent, buffers);
    }

    private WriteFrame openCollection(
        Object value,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        Collection<?> collection = (Collection<?>) value;
        return openIterator(collection.iterator(), collection.size(), parent, buffers);
    }

    private WriteFrame openEntries(
        Set<Entry<Object, Object>> entries,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        buffers.add(ByteBuffer.wrap(parseMapSize(entries.size())));
        return new WriteFrame(parent, entries.iterator(), true);
    }

    private WriteFrame openIterator(
        Iterator<?> iterator,
        int size,
        WriteFrame parent,
        List<ByteBuffer> buffers
    ) {
        buffers.add(ByteBuffer.wrap(parseArraySize(size)));
        return new WriteFrame(parent, iterator, false);
    }

    private static ByteBuffer merge(List<ByteBuffer> buffers) {
        return EzyByteBuffers.merge(buffers.toArray(new ByteBuffer[0]));
    }

    @FunctionalInterface
    private interface ContainerOpener {
        WriteFrame open(Object value, WriteFrame parent, List<ByteBuffer> buffers);
    }

    private static final class WriteFrame {
        private final WriteFrame parent;
        private final Iterator<?> iterator;
        private final boolean entries;
        private Object pendingValue;
        private boolean hasPendingValue;

        private WriteFrame(
            WriteFrame parent,
            Iterator<?> iterator,
            boolean entries
        ) {
            this.parent = parent;
            this.iterator = iterator;
            this.entries = entries;
        }
    }

    private final class ContainerParser implements EzyParser<Object, ByteBuffer> {

        private final ContainerOpener opener;

        private ContainerParser(ContainerOpener opener) {
            this.opener = opener;
        }

        @Override
        public ByteBuffer parse(Object value) {
            List<ByteBuffer> buffers = new ArrayList<>();
            writeFrames(opener.open(value, null, buffers), buffers);
            return merge(buffers);
        }
    }
}
