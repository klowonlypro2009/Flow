package com.flow.app.ai;

/** Provider-neutral contract for cloud and on-device intelligence. */
public interface AIProvider {
    void generate(String prompt, ResponseCallback callback);

    interface ResponseCallback {
        void onSuccess(String response);
        void onFailure(Throwable error);
    }
}
