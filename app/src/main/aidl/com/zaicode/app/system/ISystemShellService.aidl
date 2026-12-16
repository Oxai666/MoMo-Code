package com.zaicode.app.system;

interface ISystemShellService {
    String execute(String command, int timeoutSeconds);
    void destroy();
}
