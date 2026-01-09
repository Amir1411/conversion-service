package com.example.conversion;

import com.example.conversion.client.ApiClient;
import com.example.conversion.client.api.ConversionControllerApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class ConversionServiceClientConfiguration {

    @Bean
    public ApiClient conversionServiceApiClient(@Value("${conversion-service.url:http://localhost:8082}") String url) {
        final ApiClient api = new ApiClient();
        api.updateBaseUri(url);
        return api;
    }

    @Bean
    public ConversionControllerApi mediaControllerApi(@Value("${conversion-service.url}") String url) {
        var api = new ApiClient();
        api.updateBaseUri(url);
        ConversionControllerApi client = new ConversionControllerApi(api);
        return client;
    }
}
