package com.example.shizuku;

interface IShellService {
    void destroy() = 16777114;

    String execCommand(in String[] args) = 1;

    int getProcessUid() = 2;
}
