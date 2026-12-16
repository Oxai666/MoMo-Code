package com.claudecode.android.system;

interface ISystemShellService {
    String execute(String command, int timeoutSeconds);
    void destroy();
}
