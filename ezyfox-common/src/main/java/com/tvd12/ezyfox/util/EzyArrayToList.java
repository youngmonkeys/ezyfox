package com.tvd12.ezyfox.util;

import com.tvd12.ezyfox.entity.EzyArray;

import java.util.List;

public final class EzyArrayToList {

    private static final EzyArrayToList INSTANCE = new EzyArrayToList();

    private EzyArrayToList() {}

    public static EzyArrayToList getInstance() {
        return INSTANCE;
    }

    @SuppressWarnings("rawtypes")
    public List toList(EzyArray array) {
        return EzyEntityToCollectionConverter.toList(array);
    }
}
