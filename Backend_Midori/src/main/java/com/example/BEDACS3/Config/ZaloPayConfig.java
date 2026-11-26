package com.example.BEDACS3.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ZaloPayConfig {
    public static volatile String APP_ID = System.getenv().getOrDefault("ZALOPAY_APP_ID", "");
    public static volatile String KEY1 = System.getenv().getOrDefault("ZALOPAY_KEY1", "");
    public static volatile String KEY2 = System.getenv().getOrDefault("ZALOPAY_KEY2", "");
    public static volatile String CREATE_ORDER_URL = System.getenv().getOrDefault("ZALOPAY_CREATE_ORDER_URL", "https://sb-openapi.zalopay.vn/v2/create");
    public static volatile String QUERY_ORDER_URL = System.getenv().getOrDefault("ZALOPAY_QUERY_ORDER_URL", "https://sb-openapi.zalopay.vn/v2/query");
    public static volatile String CALLBACK_URL = System.getenv().getOrDefault("ZALOPAY_CALLBACK_URL", "https://example.com/zalopay/callback");

    @Value("${app.zalopay.app-id:}")
    public void setAppId(String val) {
        if (val != null && !val.isBlank()) APP_ID = val;
    }

    @Value("${app.zalopay.key1:}")
    public void setKey1(String val) {
        if (val != null && !val.isBlank()) KEY1 = val;
    }

    @Value("${app.zalopay.key2:}")
    public void setKey2(String val) {
        if (val != null && !val.isBlank()) KEY2 = val;
    }

    @Value("${app.zalopay.create-order-url:https://sb-openapi.zalopay.vn/v2/create}")
    public void setCreateOrderUrl(String val) {
        if (val != null && !val.isBlank()) CREATE_ORDER_URL = val;
    }

    @Value("${app.zalopay.query-order-url:https://sb-openapi.zalopay.vn/v2/query}")
    public void setQueryOrderUrl(String val) {
        if (val != null && !val.isBlank()) QUERY_ORDER_URL = val;
    }

    @Value("${app.zalopay.callback-url:https://example.com/zalopay/callback}")
    public void setCallbackUrl(String val) {
        if (val != null && !val.isBlank()) CALLBACK_URL = val;
    }
}
