package com.example.conversion.interfaces;

import com.example.conversion.model.ConversionJob;

public interface IWebhookService {

    boolean sendJobCompletionNotification(ConversionJob job);

    boolean sendJobFailureNotification(ConversionJob job);

    boolean sendJobCancellationNotification(ConversionJob job);
}
