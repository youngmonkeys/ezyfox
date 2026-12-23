package com.tvd12.ezyfox.util;

import com.tvd12.ezyfox.entity.EzyObject;

import java.util.Map;

public final class EzyObjectToMap {

    private static final EzyObjectToMap INSTANCE = new EzyObjectToMap();

    public static EzyObjectToMap getInstance() {
        return INSTANCE;
    }

    @SuppressWarnings("rawtypes")
    public Map toMap(EzyObject object) {
        return EzyEntityToCollectionConverter.toMap(object);
    }
}
