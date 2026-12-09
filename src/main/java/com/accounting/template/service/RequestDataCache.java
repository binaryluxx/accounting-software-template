package com.accounting.template.service;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.function.Supplier;

/**
 * Cache data per-request: findAll() besar (bon/perjalanan/stok/kas/mitra) hanya
 * diambil sekali per halaman walau banyak service memintanya.
 * Di luar request (scheduler/startup) langsung memanggil loader tanpa cache.
 */
@Component
public class RequestDataCache {

    @SuppressWarnings("unchecked")
    public <T> T get(String key, Supplier<T> loader) {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return loader.get();
        }
        Object cached = attrs.getAttribute(key, RequestAttributes.SCOPE_REQUEST);
        if (cached != null) {
            return (T) cached;
        }
        T value = loader.get();
        attrs.setAttribute(key, value, RequestAttributes.SCOPE_REQUEST);
        return value;
    }
}
