package com.flow.app.core;

/** Coordinates assistant requests. Implementations are introduced in later milestones. */
public interface FlowEngine {
    void submitText(String message, Callback callback);

    interface Callback {
        void onResponse(String response);
        void onError(String message);
    }
}
