package com.example.conversion.controller.model;

public class API {
    private static final String ROOT = "/api";
    public static class V1 {
        private V1() {}
        private static final String ROOT = API.ROOT + "/v1";
        public static final String CONVERSION = V1.ROOT + "/conversion";
    }
}
