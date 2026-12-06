package com.surfing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinError;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@Service
public class EngineIpcClient {
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${engine.pipe-name:\\\\.\\pipe\\surfing-ipc}")
    private String pipePath;

    public synchronized JsonNode call(String operation, Object payload) throws Exception {
        WinNT.HANDLE handle = Kernel32.INSTANCE.CreateFile(
                pipePath,
                WinNT.GENERIC_READ | WinNT.GENERIC_WRITE,
                0,
                null,
                WinNT.OPEN_EXISTING,
                0,
                null);

        if (WinNT.INVALID_HANDLE_VALUE.equals(handle)) {
            int err = Kernel32.INSTANCE.GetLastError();
            throw new IllegalStateException("Unable to open IPC pipe " + pipePath + " (error=" + err + ")");
        }

        try {
            var req = mapper.createObjectNode();
            req.put("operation", operation);
            req.set("payload", payload != null ? mapper.valueToTree(payload) : mapper.createObjectNode());
            byte[] requestBytes = (mapper.writeValueAsString(req) + "\n").getBytes(StandardCharsets.UTF_8);

            IntByReference written = new IntByReference();
            if (!Kernel32.INSTANCE.WriteFile(handle, requestBytes, requestBytes.length, written, null)) {
                int err = Kernel32.INSTANCE.GetLastError();
                throw new IllegalStateException("WriteFile failed (error=" + err + ")");
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            IntByReference read = new IntByReference();
            while (true) {
                read.setValue(0);
                boolean ok = Kernel32.INSTANCE.ReadFile(handle, buf, buf.length, read, null);
                int count = read.getValue();
                int err = Kernel32.INSTANCE.GetLastError();
                if (count > 0) {
                    for (int i = 0; i < count; i++) {
                        if (buf[i] == '\n') {
                            String line = out.toString(StandardCharsets.UTF_8).trim();
                            if (line.isEmpty()) {
                                continue;
                            }
                            return mapper.readTree(line);
                        }
                        out.write(buf[i]);
                    }
                }
                if (!ok) {
                    if (err == WinError.ERROR_MORE_DATA) {
                        continue;
                    }
                    if (err == WinError.ERROR_BROKEN_PIPE && out.size() > 0) {
                        return mapper.readTree(out.toString(StandardCharsets.UTF_8).trim());
                    }
                    throw new IllegalStateException("ReadFile failed (error=" + err + ")");
                }
                if (count == 0) {
                    throw new IllegalStateException("Empty IPC response");
                }
            }
        } finally {
            Kernel32.INSTANCE.CloseHandle(handle);
        }
    }

    public boolean isEngineAvailable() {
        try {
            JsonNode resp = call("ENGINE_HEALTH", null);
            return resp != null && resp.path("success").asBoolean(false);
        } catch (Exception e) {
            return false;
        }
    }
}
