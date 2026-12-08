package com.flow.app.actions;

/** Describes a requested device action without executing it. */
public final class ActionRequest {
    private final String actionId;
    private final boolean requiresConfirmation;

    public ActionRequest(String actionId, boolean requiresConfirmation) {
        this.actionId = actionId;
        this.requiresConfirmation = requiresConfirmation;
    }

    public String getActionId() { return actionId; }
    public boolean requiresConfirmation() { return requiresConfirmation; }
}
