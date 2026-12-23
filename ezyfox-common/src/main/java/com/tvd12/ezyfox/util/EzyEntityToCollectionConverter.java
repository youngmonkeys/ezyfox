package com.tvd12.ezyfox.util;

import com.tvd12.ezyfox.entity.EzyArray;
import com.tvd12.ezyfox.entity.EzyObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

final class EzyEntityToCollectionConverter {

    private EzyEntityToCollectionConverter() {}

    @SuppressWarnings("rawtypes")
    static List toList(EzyArray array) {
        return (List) convert(array);
    }

    @SuppressWarnings("rawtypes")
    static Map toMap(EzyObject object) {
        return (Map) convert(object);
    }

    private static Object convert(Object root) {
        Frame frame = new Frame(null, root);
        while (true) {
            if (!frame.hasNextItem()) {
                Object result = frame.result();
                if (frame.parent == null) {
                    return result;
                }
                frame = frame.parent;
                frame.accept(result);
                continue;
            }
            Object item = frame.nextItem();
            if (isEntity(item)) {
                frame = new Frame(frame, item);
            } else {
                frame.accept(item);
            }
        }
    }

    private static boolean isEntity(Object value) {
        return value instanceof EzyArray || value instanceof EzyObject;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static final class Frame {
        private final Frame parent;
        private final EzyArray array;
        private final EzyObject object;
        private final List list;
        private final Map map;
        private final Iterator<Object> keys;
        private int index;
        private Object rawKey;
        private Object key;
        private boolean waitingValue;

        private Frame(Frame parent, Object entity) {
            this.parent = parent;
            if (entity instanceof EzyArray) {
                this.array = (EzyArray) entity;
                this.object = null;
                this.list = new ArrayList<>();
                this.map = null;
                this.keys = null;
            } else {
                this.array = null;
                this.object = (EzyObject) entity;
                this.list = null;
                this.map = new HashMap<>();
                this.keys = object.keySet().iterator();
            }
        }

        private boolean hasNextItem() {
            if (array != null) {
                return index < array.size();
            }
            return waitingValue || keys.hasNext();
        }

        private Object nextItem() {
            if (array != null) {
                return array.get(index++);
            }
            if (waitingValue) {
                return object.get(rawKey);
            }
            rawKey = keys.next();
            return rawKey;
        }

        private void accept(Object value) {
            if (array != null) {
                list.add(value);
            } else if (waitingValue) {
                map.put(key, value);
                rawKey = null;
                key = null;
                waitingValue = false;
            } else {
                key = value;
                waitingValue = true;
            }
        }

        private Object result() {
            return array != null ? list : map;
        }
    }
}
