package com.yngs.lab.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/** 分页参数规范化与实体分页 → VO 分页转换。分页 data 序列化为 {records,total,current,size,pages}。 */
public final class PageHelper {

    private PageHelper() { }

    public static <T> Page<T> of(long page, long size) {
        long p = page < 1 ? 1 : page;
        long s = size < 1 ? 10 : Math.min(size, 100);
        return Page.of(p, s);
    }

    public static <E, V> IPage<V> convert(IPage<E> source, List<V> records) {
        Page<V> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        target.setRecords(records);
        return target;
    }

    public static <V> IPage<V> empty(long page, long size) {
        Page<V> target = of(page, size);
        target.setTotal(0);
        target.setRecords(List.of());
        return target;
    }
}
